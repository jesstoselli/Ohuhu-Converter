import re
from collections import Counter, defaultdict
from dataclasses import dataclass
from pathlib import Path
from typing import Dict, List, Optional, Tuple
from xml.etree import ElementTree as ET
from zipfile import ZipFile

from tools.catalog.model import Cmyk, Rgb


MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
OFFICE_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
PACKAGE_REL = "http://schemas.openxmlformats.org/package/2006/relationships"
NS = {"m": MAIN, "r": OFFICE_REL, "p": PACKAGE_REL}


@dataclass(frozen=True)
class SpreadsheetColorRow:
    excel_row: int
    current_name: str
    current_code: str
    former_code: str
    former_name: str
    hex: str
    rgb: Rgb
    brightness: float
    cmyk: Cmyk
    swatch_hex: Optional[str]


@dataclass(frozen=True)
class SpreadsheetSet:
    name: str
    expected_size: int


@dataclass(frozen=True)
class SpreadsheetSetMembership:
    current_code: str
    set_name: str


@dataclass(frozen=True)
class SpreadsheetImport:
    title: str
    rows: List[SpreadsheetColorRow]
    marker_sets: List[SpreadsheetSet]
    set_memberships: List[SpreadsheetSetMembership]
    set_only_current_codes: List[str]
    warnings: List[str]


@dataclass(frozen=True)
class _Cell:
    value: str
    style: int


def import_spreadsheet(path: Path) -> SpreadsheetImport:
    with ZipFile(path) as archive:
        shared_strings = _shared_strings(archive)
        sheets = _read_sheets(archive, shared_strings)
        swatch_fills = _style_fills(archive)

    marker_rows = sheets["Marcadores"]
    set_rows = sheets["Sets"]
    map_rows = sheets["Mapa por set"]
    control_rows = sheets["Controle Sets"]

    colors = _parse_colors(marker_rows, swatch_fills)
    marker_sets = _parse_control_sets(control_rows)
    memberships = _parse_memberships(map_rows)
    _validate_set_matrix(set_rows, marker_sets, memberships)
    _validate_marker_set_columns(marker_rows, memberships)

    warnings = _color_warnings(marker_rows, colors)
    color_codes = {row.current_code for row in colors}
    membership_codes = {item.current_code for item in memberships}
    set_only = sorted(membership_codes - color_codes)
    if set_only:
        warnings.append("set-only-current-codes:" + ",".join(set_only))

    return SpreadsheetImport(
        title=marker_rows[1][1].value,
        rows=colors,
        marker_sets=marker_sets,
        set_memberships=memberships,
        set_only_current_codes=set_only,
        warnings=sorted(warnings),
    )


def _shared_strings(archive: ZipFile) -> List[str]:
    root = ET.fromstring(archive.read("xl/sharedStrings.xml"))
    return [
        "".join(text.text or "" for text in item.iter("{%s}t" % MAIN))
        for item in root.findall("m:si", NS)
    ]


def _target_path(target: str) -> str:
    value = target.lstrip("/")
    return value if value.startswith("xl/") else "xl/" + value


def _read_sheets(archive: ZipFile, shared_strings: List[str]):
    workbook = ET.fromstring(archive.read("xl/workbook.xml"))
    relationships = ET.fromstring(archive.read("xl/_rels/workbook.xml.rels"))
    targets = {
        item.attrib["Id"]: _target_path(item.attrib["Target"])
        for item in relationships.findall("p:Relationship", NS)
    }
    result = {}
    for sheet in workbook.findall(".//m:sheet", NS):
        relation_id = sheet.attrib["{%s}id" % OFFICE_REL]
        root = ET.fromstring(archive.read(targets[relation_id]))
        rows: Dict[int, Dict[int, _Cell]] = {}
        for row in root.findall(".//m:sheetData/m:row", NS):
            row_number = int(row.attrib["r"])
            cells = {}
            for cell in row.findall("m:c", NS):
                column = _column_number(cell.attrib["r"])
                value_node = cell.find("m:v", NS)
                value = "" if value_node is None else (value_node.text or "")
                if cell.attrib.get("t") == "s" and value:
                    value = shared_strings[int(value)]
                elif cell.attrib.get("t") == "inlineStr":
                    value = "".join(
                        text.text or "" for text in cell.iter("{%s}t" % MAIN)
                    )
                cells[column] = _Cell(value=value, style=int(cell.attrib.get("s", "0")))
            rows[row_number] = cells
        result[sheet.attrib["name"]] = rows
    return result


def _column_number(reference: str) -> int:
    letters = re.match(r"[A-Z]+", reference).group(0)
    number = 0
    for letter in letters:
        number = number * 26 + ord(letter) - 64
    return number


def _style_fills(archive: ZipFile) -> Dict[int, Optional[str]]:
    root = ET.fromstring(archive.read("xl/styles.xml"))
    fills = root.find("m:fills", NS)
    cell_xfs = root.find("m:cellXfs", NS)
    result = {}
    for index, style in enumerate(cell_xfs):
        fill = fills[int(style.attrib.get("fillId", "0"))]
        foreground = fill.find(".//m:fgColor", NS)
        rgb = None if foreground is None else foreground.attrib.get("rgb")
        if rgb and len(rgb) == 8:
            rgb = "#" + rgb[2:].upper()
        result[index] = rgb
    return result


def _value(rows, row: int, column: int) -> str:
    return rows.get(row, {}).get(column, _Cell("", 0)).value.strip()


def _parse_colors(rows, style_fills) -> List[SpreadsheetColorRow]:
    result = []
    tuple3 = re.compile(r"^\((\d+), (\d+), (\d+)\)$")
    tuple4 = re.compile(r"^\((\d+), (\d+), (\d+), (\d+)\)$")
    for row_number in sorted(number for number in rows if number >= 3):
        current_code = _value(rows, row_number, 2)
        if not current_code:
            continue
        required = [_value(rows, row_number, column) for column in (1, 2, 3, 4, 5, 7, 8, 9)]
        if not all(required):
            raise ValueError("missing-color-data:row-%d" % row_number)
        rgb_match = tuple3.fullmatch(required[5])
        cmyk_match = tuple4.fullmatch(required[7])
        if not rgb_match or not cmyk_match or not re.fullmatch(r"#[0-9A-Fa-f]{6}", required[4]):
            raise ValueError("malformed-color-data:row-%d" % row_number)
        rgb = Rgb(*map(int, rgb_match.groups()))
        cmyk = Cmyk(*map(int, cmyk_match.groups()))
        hex_value = required[4].upper()
        if hex_value != "#%02X%02X%02X" % rgb.as_tuple():
            raise ValueError("hex-rgb-mismatch:row-%d" % row_number)
        brightness = float(required[6])
        expected_brightness = 0.299 * rgb.red + 0.587 * rgb.green + 0.114 * rgb.blue
        if abs(brightness - expected_brightness) > 1e-9:
            raise ValueError("brightness-mismatch:row-%d" % row_number)
        swatch_style = rows[row_number].get(6, _Cell("", 0)).style
        result.append(
            SpreadsheetColorRow(
                excel_row=row_number,
                current_name=required[0],
                current_code=current_code,
                former_code=required[2],
                former_name=required[3],
                hex=hex_value,
                rgb=rgb,
                brightness=brightness,
                cmyk=cmyk,
                swatch_hex=style_fills.get(swatch_style),
            )
        )
    return result


def _parse_control_sets(rows) -> List[SpreadsheetSet]:
    result = []
    for row_number in sorted(number for number in rows if 3 <= number <= 17):
        name = _value(rows, row_number, 1)
        if not name:
            continue
        expected = int(float(_value(rows, row_number, 2)))
        extracted = int(float(_value(rows, row_number, 3)))
        status = _value(rows, row_number, 4)
        if status != "OK" or expected != extracted:
            raise ValueError("set-control-failed:%s:%d:%d:%s" % (name, expected, extracted, status))
        result.append(SpreadsheetSet(name=name, expected_size=expected))
    if len(result) != 15:
        raise ValueError("unexpected-set-count:%d" % len(result))
    return result


def _parse_memberships(rows) -> List[SpreadsheetSetMembership]:
    result = []
    for row_number in sorted(number for number in rows if number >= 3):
        code = _value(rows, row_number, 1)
        set_name = _value(rows, row_number, 2)
        if code and set_name:
            result.append(SpreadsheetSetMembership(code, set_name))
    if len(result) != len(set(result)):
        raise ValueError("duplicate-set-membership")
    return result


def _validate_set_matrix(rows, marker_sets, memberships):
    set_names = [_value(rows, 2, column) for column in range(4, 19)]
    if set_names != [item.name for item in marker_sets]:
        raise ValueError("set-order-disagreement")
    matrix = set()
    declared_counts = {}
    for row_number in sorted(number for number in rows if number >= 3):
        code = _value(rows, row_number, 1)
        if not code:
            continue
        declared_counts[code] = int(float(_value(rows, row_number, 3) or "0"))
        for offset, set_name in enumerate(set_names, start=4):
            if _value(rows, row_number, offset) == "Sim":
                matrix.add(SpreadsheetSetMembership(code, set_name))
    normalized = set(memberships)
    if matrix != normalized:
        raise ValueError("set-matrix-map-disagreement")
    actual_by_code = Counter(item.current_code for item in memberships)
    for code, count in declared_counts.items():
        if actual_by_code[code] != count:
            raise ValueError("set-count-disagreement:%s:%d:%d" % (code, count, actual_by_code[code]))
    actual_by_set = Counter(item.set_name for item in memberships)
    for marker_set in marker_sets:
        if actual_by_set[marker_set.name] != marker_set.expected_size:
            raise ValueError(
                "set-size-disagreement:%s:%d:%d"
                % (marker_set.name, marker_set.expected_size, actual_by_set[marker_set.name])
            )


def _validate_marker_set_columns(rows, memberships):
    by_code = defaultdict(list)
    for item in memberships:
        by_code[item.current_code].append(item.set_name)
    for row_number in sorted(number for number in rows if number >= 3):
        code = _value(rows, row_number, 2)
        if not code:
            continue
        listed = [value.strip() for value in _value(rows, row_number, 10).split(",") if value.strip()]
        count = int(float(_value(rows, row_number, 11) or "0"))
        if listed != by_code[code] or count != len(by_code[code]):
            raise ValueError("marker-set-columns-disagreement:%s" % code)


def _color_warnings(marker_rows, colors):
    warnings = []
    title = _value(marker_rows, 1, 1)
    if "320" in title and len(colors) == 341:
        warnings.append("spreadsheet-title-count-mismatch:320:341")
    for field_name, values in (
        ("current-name", [row.current_name for row in colors]),
        ("former-name", [row.former_name for row in colors]),
    ):
        for value, count in Counter(values).items():
            if count > 1:
                warnings.append("duplicate-%s:%s:%d" % (field_name, value, count))
    for row in colors:
        if row.swatch_hex and row.swatch_hex.upper() != row.hex:
            warnings.append("spreadsheet-swatch-mismatch:%s" % row.current_code)
    return warnings
