import argparse
import json
import os
import sys
import tempfile
from pathlib import Path

from tools.catalog.model import CatalogMetadata
from tools.catalog.pdf_importer import import_pdf
from tools.catalog.reconcile import reconcile
from tools.catalog.validate import validate_catalog
from tools.catalog.xlsx_importer import import_spreadsheet


def write_outputs(result, output: Path):
    report = validate_catalog(result.catalog)
    if not report.is_valid:
        raise ValueError("invalid-catalog:\n" + "\n".join(report.errors))

    output.mkdir(parents=True, exist_ok=True)
    catalog_text = json.dumps(
        result.catalog.to_dict(),
        ensure_ascii=False,
        indent=2,
        sort_keys=True,
    ) + "\n"
    audit_text = _audit_markdown(result, report)

    with tempfile.TemporaryDirectory(prefix="catalog-output-", dir=str(output.parent)) as temp:
        temporary = Path(temp)
        catalog_temp = temporary / "catalog.json"
        audit_temp = temporary / "audit.md"
        catalog_temp.write_text(catalog_text, encoding="utf-8")
        audit_temp.write_text(audit_text, encoding="utf-8")
        os.replace(str(catalog_temp), str(output / "catalog.json"))
        os.replace(str(audit_temp), str(output / "audit.md"))


def _audit_markdown(result, validation):
    catalog = result.catalog
    edges = {(item.source_marker_id, item.target_marker_id) for item in catalog.matches}
    non_reciprocal = sum((target, source) not in edges for source, target in edges)
    source_only = [item for item in catalog.markers if item.source_only]
    warnings = sorted(set(result.warnings + validation.warnings))
    lines = [
        "# Ohuhu Converter Catalog Audit",
        "",
        "- Catalog version: `%s`" % catalog.metadata.catalog_version,
        "- Generated at: `%s`" % catalog.metadata.generated_at,
        "- Marker identities: %d" % len(catalog.markers),
        "- Ohuhu colors: %d" % len(catalog.ohuhu_colors),
        "- Directional matches: %d" % len(catalog.matches),
        "- Marker sets: %d" % len(catalog.marker_sets),
        "- Set memberships: %d" % len(catalog.set_memberships),
        "- Source-only identities: %d" % len(source_only),
        "- Non-reciprocal match edges: %d" % non_reciprocal,
        "- Blocking validation errors: 0",
        "",
        "## Sources",
        "",
    ]
    for summary in catalog.metadata.source_summaries:
        details = ", ".join(
            "%s=%s" % (key, summary[key])
            for key in sorted(summary)
            if key not in {"document", "source"}
        )
        lines.append("- %s: %s" % (summary.get("document", summary.get("source")), details))

    lines.extend(["", "## Marker sets", ""])
    for marker_set in catalog.marker_sets:
        lines.append("- %s: %d" % (marker_set.name, marker_set.expected_size))

    lines.extend(["", "## Applied corrections", ""])
    if result.corrections_applied:
        for correction in result.corrections_applied:
            lines.append(
                "- `%s` %s: `%s` -> `%s` - %s"
                % (
                    correction["locator"],
                    correction["field"],
                    correction["original"],
                    correction["replacement"],
                    correction["reason"],
                )
            )
    else:
        lines.append("- None")

    lines.extend(["", "## Source-only identities", ""])
    for marker in source_only:
        lines.append("- `%s` (%s)" % (marker.code, marker.system.value))

    lines.extend(["", "## Warnings", ""])
    if warnings:
        lines.extend("- `%s`" % warning for warning in warnings)
    else:
        lines.append("- None")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--xlsx", type=Path, required=True)
    parser.add_argument("--pdf", type=Path, required=True)
    parser.add_argument("--corrections", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--catalog-version", required=True)
    parser.add_argument("--generated-at", required=True)
    args = parser.parse_args()

    spreadsheet = import_spreadsheet(args.xlsx)
    pdf = import_pdf(args.pdf)
    correction_payload = json.loads(args.corrections.read_text(encoding="utf-8"))
    corrections = correction_payload.get("corrections", [])
    correction_errors = _validate_corrections(correction_payload)
    if correction_errors:
        for error in correction_errors:
            print(error, file=sys.stderr)
        return 2

    metadata = CatalogMetadata(
        schema_version=1,
        catalog_version=args.catalog_version,
        generated_at=args.generated_at,
        source_summaries=[
            {
                "source": "spreadsheet",
                "document": args.xlsx.name,
                "colors": len(spreadsheet.rows),
                "sets": len(spreadsheet.marker_sets),
                "setMemberships": len(spreadsheet.set_memberships),
                "setOnlyCodes": len(spreadsheet.set_only_current_codes),
            },
            {
                "source": "pdf",
                "document": args.pdf.name,
                "copicMarkers": len(pdf.copic_markers),
                "ohuhuMarkers": len(pdf.ohuhu_markers),
                "copicToOhuhuEdges": len(pdf.copic_to_ohuhu),
                "ohuhuToCopicEdges": len(pdf.ohuhu_to_copic),
            },
        ],
    )
    result = reconcile(spreadsheet, pdf, corrections, metadata)
    validation = validate_catalog(result.catalog)
    if not validation.is_valid:
        for error in validation.errors:
            print(error, file=sys.stderr)
        return 2
    write_outputs(result, args.output)
    return 0


def _validate_corrections(payload):
    errors = []
    if payload.get("schemaVersion") != 1:
        errors.append("unsupported-corrections-schema")
    for index, correction in enumerate(payload.get("corrections", [])):
        for field in ("source", "locator", "field", "original", "replacement", "reason"):
            if not str(correction.get(field, "")).strip():
                errors.append("invalid-correction:%d:%s" % (index, field))
    return errors


if __name__ == "__main__":
    raise SystemExit(main())
