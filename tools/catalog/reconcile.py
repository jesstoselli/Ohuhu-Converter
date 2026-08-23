import re
import unicodedata
from dataclasses import dataclass, replace
from typing import Dict, List

from tools.catalog.model import (
    Catalog,
    CatalogMetadata,
    ColorMatch,
    MarkerIdentity,
    MarkerSet,
    MarkerSetMembership,
    MarkerSystem,
    OhuhuColor,
    ReviewStatus,
)
from tools.catalog.pdf_importer import PdfImport, PdfMatchRow
from tools.catalog.xlsx_importer import SpreadsheetImport


@dataclass(frozen=True)
class ReconciliationResult:
    catalog: Catalog
    warnings: List[str]
    corrections_applied: List[Dict[str, str]]


def normalize_code(code):
    return code.strip().upper()


def marker_id(system, code):
    return "%s:%s" % (system.value, normalize_code(code).lower())


def color_id(current_code):
    return "ohuhu_color:%s" % normalize_code(current_code).lower()


def set_id(name):
    ascii_name = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode()
    slug = re.sub(r"[^a-z0-9]+", "-", ascii_name.lower()).strip("-")
    return "set:%s" % slug


def reconcile(
    spreadsheet: SpreadsheetImport,
    pdf: PdfImport,
    corrections: List[Dict[str, str]],
    metadata: CatalogMetadata,
) -> ReconciliationResult:
    markers: Dict[str, MarkerIdentity] = {}
    colors = []
    warnings = list(spreadsheet.warnings) + list(pdf.warnings)
    applied = []

    def add_marker(marker: MarkerIdentity):
        existing = markers.get(marker.id)
        if existing is None:
            markers[marker.id] = marker
            return
        if existing.name and marker.name and _normalize_name(existing.name) != _normalize_name(marker.name):
            warnings.append(
                "marker-name-disagreement:%s:%s<>%s"
                % (marker.id, existing.name, marker.name)
            )
        if existing.source_only and not marker.source_only:
            markers[marker.id] = marker
        elif existing.name is None and marker.name:
            markers[marker.id] = replace(existing, name=marker.name)

    for row in spreadsheet.rows:
        current_id = marker_id(MarkerSystem.OHUHU_CURRENT, row.current_code)
        former_id = marker_id(MarkerSystem.OHUHU_FORMER, row.former_code)
        add_marker(
            MarkerIdentity(
                current_id,
                MarkerSystem.OHUHU_CURRENT,
                normalize_code(row.current_code),
                row.current_name,
                ReviewStatus.VERIFIED,
                False,
            )
        )
        add_marker(
            MarkerIdentity(
                former_id,
                MarkerSystem.OHUHU_FORMER,
                normalize_code(row.former_code),
                row.former_name,
                ReviewStatus.VERIFIED,
                False,
            )
        )
        colors.append(
            OhuhuColor(
                color_id(row.current_code),
                current_id,
                former_id,
                row.hex,
                row.rgb,
                row.cmyk,
                row.brightness,
                ReviewStatus.VERIFIED,
            )
        )

    marker_sets = [
        MarkerSet(set_id(item.name), item.name, item.expected_size)
        for item in spreadsheet.marker_sets
    ]
    set_lookup = {item.name: set_id(item.name) for item in spreadsheet.marker_sets}
    memberships = []
    for item in spreadsheet.set_memberships:
        current_id = marker_id(MarkerSystem.OHUHU_CURRENT, item.current_code)
        if current_id not in markers:
            add_marker(
                MarkerIdentity(
                    current_id,
                    MarkerSystem.OHUHU_CURRENT,
                    normalize_code(item.current_code),
                    None,
                    ReviewStatus.NEEDS_REVIEW,
                    True,
                )
            )
        memberships.append(MarkerSetMembership(current_id, set_lookup[item.set_name]))

    for item in pdf.copic_markers:
        add_marker(
            MarkerIdentity(
                marker_id(MarkerSystem.COPIC, item.code),
                MarkerSystem.COPIC,
                normalize_code(item.code),
                item.name,
                ReviewStatus.IMPORTED,
                False,
            )
        )
    for item in pdf.ohuhu_markers:
        identity = marker_id(MarkerSystem.OHUHU_FORMER, item.code)
        add_marker(
            MarkerIdentity(
                identity,
                MarkerSystem.OHUHU_FORMER,
                normalize_code(item.code),
                item.name,
                ReviewStatus.NEEDS_REVIEW if identity not in markers else ReviewStatus.IMPORTED,
                identity not in markers,
            )
        )

    match_by_pair = {}
    for raw_match in pdf.copic_to_ohuhu + pdf.ohuhu_to_copic:
        corrected_match, correction = _apply_match_correction(raw_match, corrections)
        if correction and correction not in applied:
            applied.append(correction)
        source_id = marker_id(corrected_match.source_system, corrected_match.source_code)
        target_id = marker_id(corrected_match.target_system, corrected_match.target_code)
        _ensure_endpoint(markers, source_id, corrected_match.source_system, corrected_match.source_code)
        _ensure_endpoint(markers, target_id, corrected_match.target_system, corrected_match.target_code)
        source_only = markers[source_id].source_only or markers[target_id].source_only
        note = correction["reason"] if correction else None
        pair = source_id, target_id
        if pair not in match_by_pair:
            match_by_pair[pair] = ColorMatch(
                id="match:%s->%s" % pair,
                source_marker_id=source_id,
                target_marker_id=target_id,
                quality=corrected_match.quality,
                source=corrected_match.source,
                review_status=(
                    ReviewStatus.NEEDS_REVIEW if source_only else ReviewStatus.IMPORTED
                ),
                note=note,
            )

    for correction in corrections:
        if (
            correction.get("source") == "spreadsheet"
            and correction.get("field") == "swatchHex"
            and "spreadsheet-swatch-mismatch:E47" in spreadsheet.warnings
            and correction not in applied
        ):
            applied.append(correction)

    return ReconciliationResult(
        catalog=Catalog(
            metadata=metadata,
            markers=sorted(markers.values(), key=lambda item: item.id),
            ohuhu_colors=sorted(colors, key=lambda item: item.id),
            matches=sorted(match_by_pair.values(), key=lambda item: item.id),
            marker_sets=marker_sets,
            set_memberships=sorted(
                memberships, key=lambda item: (item.set_id, item.marker_id)
            ),
        ),
        warnings=sorted(set(warnings)),
        corrections_applied=sorted(applied, key=lambda item: item["locator"]),
    )


def _normalize_name(value):
    return re.sub(r"[^a-z0-9]", "", value.lower())


def _ensure_endpoint(markers, identity, system, code):
    if identity not in markers:
        markers[identity] = MarkerIdentity(
            identity,
            system,
            normalize_code(code),
            None,
            ReviewStatus.NEEDS_REVIEW,
            True,
        )


def _apply_match_correction(match: PdfMatchRow, corrections):
    for correction in corrections:
        if (
            correction.get("source") == "pdf"
            and correction.get("field") == "targetCode"
            and normalize_code(correction.get("original", ""))
            == normalize_code(match.target_code)
        ):
            return replace(match, target_code=correction["replacement"]), correction
    return match, None
