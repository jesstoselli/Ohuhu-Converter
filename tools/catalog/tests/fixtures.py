from tools.catalog.model import (
    Catalog,
    CatalogMetadata,
    Cmyk,
    MarkerSet,
    MarkerSetMembership,
    Rgb,
)
from tools.catalog.pdf_importer import PdfImport, PdfMarkerRow, PdfMatchRow
from tools.catalog.model import MatchQuality, MarkerSystem, SourceLocator
from tools.catalog.xlsx_importer import (
    SpreadsheetColorRow,
    SpreadsheetImport,
    SpreadsheetSet,
    SpreadsheetSetMembership,
)


SOURCE = SourceLocator("fixture", page=1, row=1)


def reconcile_fixture(
    copic_to_ohuhu=None,
    spreadsheet_codes=None,
    copic_markers=None,
    set_only_memberships=None,
):
    from tools.catalog.reconcile import reconcile

    spreadsheet_codes = spreadsheet_codes or [("B03", "B030")]
    copic_markers = copic_markers or []
    set_only_memberships = set_only_memberships or []
    color_rows = [
        SpreadsheetColorRow(
            excel_row=index + 3,
            current_name="Current " + current,
            current_code=current,
            former_code=former,
            former_name="Former " + former,
            hex="#112233",
            rgb=Rgb(17, 34, 51),
            brightness=30.855,
            cmyk=Cmyk(67, 33, 0, 80),
            swatch_hex="#112233",
        )
        for index, (current, former) in enumerate(spreadsheet_codes)
    ]
    set_names = sorted({set_name for _, set_name in set_only_memberships})
    spreadsheet = SpreadsheetImport(
        title="Fixture",
        rows=color_rows,
        marker_sets=[SpreadsheetSet(name, 1) for name in set_names],
        set_memberships=[
            SpreadsheetSetMembership(code, name)
            for code, name in set_only_memberships
        ],
        set_only_current_codes=sorted({code for code, _ in set_only_memberships}),
        warnings=[],
    )
    parsed_copic = [
        PdfMarkerRow(
            MarkerSystem.COPIC,
            code,
            name,
            MatchQuality.UNSPECIFIED,
            SOURCE,
        )
        for code, name in copic_markers
    ]
    edges = []
    for source_code, target_code in copic_to_ohuhu or []:
        if source_code not in {item.code for item in parsed_copic}:
            parsed_copic.append(
                PdfMarkerRow(
                    MarkerSystem.COPIC,
                    source_code,
                    "Copic " + source_code,
                    MatchQuality.UNSPECIFIED,
                    SOURCE,
                )
            )
        edges.append(
            PdfMatchRow(
                MarkerSystem.COPIC,
                source_code,
                MarkerSystem.OHUHU_FORMER,
                target_code,
                MatchQuality.UNSPECIFIED,
                SOURCE,
            )
        )
    pdf = PdfImport(parsed_copic, [], edges, [], [])
    return reconcile(
        spreadsheet,
        pdf,
        corrections=[],
        metadata=CatalogMetadata(1, "test", "2026-08-23T00:00:00Z", []),
    )


def make_valid_catalog(
    target_marker_id="ohuhu_former:b030",
    hex="#112233",
    rgb=(17, 34, 51),
    expected_set_size=1,
    membership_count=1,
):
    result = reconcile_fixture(copic_to_ohuhu=[("B00", "B030")])
    catalog = result.catalog
    color = catalog.ohuhu_colors[0]
    color = color.__class__(
        color.id,
        color.current_marker_id,
        color.former_marker_id,
        hex,
        Rgb(*rgb),
        color.cmyk,
        color.brightness,
        color.review_status,
    )
    match = catalog.matches[0]
    match = match.__class__(
        match.id,
        match.source_marker_id,
        target_marker_id,
        match.quality,
        match.source,
        match.review_status,
        match.note,
    )
    marker_set = MarkerSet("set:test", "Test", expected_set_size)
    memberships = [
        MarkerSetMembership("ohuhu_current:b03", "set:test")
        for _ in range(membership_count)
    ]
    return Catalog(
        metadata=catalog.metadata,
        markers=catalog.markers,
        ohuhu_colors=[color],
        matches=[match],
        marker_sets=[marker_set],
        set_memberships=memberships,
    )


def make_valid_reconciliation():
    return reconcile_fixture(
        copic_to_ohuhu=[("B00", "B030")],
        set_only_memberships=[("E111", "104 Colors")],
    )
