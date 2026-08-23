import re
from dataclasses import dataclass
from pathlib import Path
from typing import List, Optional

import pdfplumber

from tools.catalog.model import MatchQuality, MarkerSystem, SourceLocator


@dataclass(frozen=True)
class PdfMarkerRow:
    system: MarkerSystem
    code: str
    name: Optional[str]
    quality: MatchQuality
    source: SourceLocator


@dataclass(frozen=True)
class PdfMatchRow:
    source_system: MarkerSystem
    source_code: str
    target_system: MarkerSystem
    target_code: str
    quality: MatchQuality
    source: SourceLocator


@dataclass(frozen=True)
class PdfImport:
    copic_markers: List[PdfMarkerRow]
    ohuhu_markers: List[PdfMarkerRow]
    copic_to_ohuhu: List[PdfMatchRow]
    ohuhu_to_copic: List[PdfMatchRow]
    warnings: List[str]


def parse_marker_cell(text: str, system: MarkerSystem) -> PdfMarkerRow:
    return _parse_marker_cell(
        _clean_cell(text),
        system,
        SourceLocator(document="Copic Ohuhu Honolulu Cross Reference"),
    )


def parse_match_codes(text: str) -> List[str]:
    return [item.strip() for item in re.split(r"\s*/\s*", _clean_cell(text)) if item.strip()]


def import_pdf(path: Path) -> PdfImport:
    copic_markers = []
    ohuhu_markers = []
    copic_to_ohuhu = []
    ohuhu_to_copic = []
    warnings = []

    with pdfplumber.open(str(path)) as document:
        for page_number, page in enumerate(document.pages, start=1):
            tables = page.extract_tables()
            if len(tables) != 1:
                raise ValueError("unexpected-pdf-table-count:page-%d:%d" % (page_number, len(tables)))
            for table_row, raw_row in enumerate(tables[0], start=1):
                values = list(raw_row or []) + [None, None, None, None]
                copic_cell, ohuhu_target, ohuhu_cell, copic_target = [
                    _clean_cell(value or "") for value in values[:4]
                ]
                source = SourceLocator(
                    document="Copic Ohuhu Honolulu Cross Reference",
                    page=page_number,
                    row=table_row,
                )

                if _is_copic_marker_cell(copic_cell):
                    if copic_cell == "BG15.Aqua" or copic_cell == "Skin YR65 Atoll":
                        warnings.append("pdf-cell-repair:page-%d:%s" % (page_number, copic_cell))
                    copic = _parse_marker_cell(copic_cell, MarkerSystem.COPIC, source)
                    copic_markers.append(copic)
                    for target_code in parse_match_codes(ohuhu_target):
                        copic_to_ohuhu.append(
                            PdfMatchRow(
                                source_system=MarkerSystem.COPIC,
                                source_code=copic.code,
                                target_system=MarkerSystem.OHUHU_FORMER,
                                target_code=target_code,
                                quality=MatchQuality.UNSPECIFIED,
                                source=source,
                            )
                        )

                if _is_ohuhu_marker_cell(ohuhu_cell):
                    ohuhu = _parse_marker_cell(ohuhu_cell, MarkerSystem.OHUHU_FORMER, source)
                    ohuhu_markers.append(ohuhu)
                    for target_code in parse_match_codes(copic_target):
                        ohuhu_to_copic.append(
                            PdfMatchRow(
                                source_system=MarkerSystem.OHUHU_FORMER,
                                source_code=ohuhu.code,
                                target_system=MarkerSystem.COPIC,
                                target_code=target_code,
                                quality=ohuhu.quality,
                                source=source,
                            )
                        )

    _require_unique_codes(copic_markers, "copic")
    _require_unique_codes(ohuhu_markers, "ohuhu")
    return PdfImport(
        copic_markers=copic_markers,
        ohuhu_markers=ohuhu_markers,
        copic_to_ohuhu=copic_to_ohuhu,
        ohuhu_to_copic=ohuhu_to_copic,
        warnings=sorted(warnings),
    )


def _clean_cell(text: str) -> str:
    return re.sub(r"\s+", " ", text.replace("\n", " ")).strip()


def _is_copic_marker_cell(text: str) -> bool:
    if not text or text.startswith("Copic Number") or text.startswith("* Matches"):
        return False
    return re.fullmatch(r"\d+", text) is None


def _is_ohuhu_marker_cell(text: str) -> bool:
    return bool(text and text != "Ohuhu Number & Name CS Match")


def _parse_marker_cell(text: str, system: MarkerSystem, source: SourceLocator) -> PdfMarkerRow:
    cleaned = _clean_cell(text)
    approximate = cleaned.startswith("*")
    cleaned = cleaned.lstrip("*").strip()

    if system == MarkerSystem.COPIC and cleaned == "BG15.Aqua":
        code, name = "BG15", "Aqua"
    elif system == MarkerSystem.COPIC and cleaned == "Skin YR65 Atoll":
        code, name = "YR65", "Atoll"
    else:
        parts = cleaned.split(maxsplit=1)
        if not parts:
            raise ValueError("empty-marker-cell")
        code = parts[0]
        name = parts[1].strip() if len(parts) == 2 and parts[1].strip() else None

    return PdfMarkerRow(
        system=system,
        code=code,
        name=name,
        quality=MatchQuality.APPROXIMATE if approximate else MatchQuality.UNSPECIFIED,
        source=source,
    )


def _require_unique_codes(markers: List[PdfMarkerRow], label: str):
    codes = [marker.code for marker in markers]
    duplicates = sorted({code for code in codes if codes.count(code) > 1})
    if duplicates:
        raise ValueError("duplicate-%s-codes:%s" % (label, ",".join(duplicates)))
