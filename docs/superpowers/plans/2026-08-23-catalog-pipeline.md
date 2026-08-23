# Ohuhu Converter Catalog Pipeline Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a deterministic development-time pipeline that imports the supplied Ohuhu XLSX and Copic/Ohuhu PDF, preserves directional provenance, applies explicit corrections, validates the graph, and emits the offline runtime catalog plus an audit report.

**Architecture:** A Python 3.9-compatible command-line tool uses standard-library XLSX parsing and `pdfplumber` table extraction. Importers produce source records; reconciliation creates normalized marker identities, Ohuhu colors, marker sets, memberships, and directed matches; a validator blocks unsafe output before deterministic JSON serialization.

**Tech Stack:** Python 3.9+, `pdfplumber` 0.11.8, standard-library `unittest`, JSON, XML/ZIP parsing.

**Spec:** `docs/superpowers/specs/2026-08-23-ohuhu-converter-design.md`

## Global Constraints

- Raw XLSX and PDF files stay outside Git until redistribution rights are confirmed.
- Runtime data must remain completely offline and contain no remote URLs required for operation.
- Preserve mapping direction; never synthesize a reverse match.
- Unmarked source matches use quality `unspecified`; only starred Ohuhu PDF records use `approximate`.
- Every correction records its original value, replacement, reason, and source locator.
- Every match endpoint resolves to a `MarkerIdentity`, including source-only identities.
- Set membership resolves to current-code marker identities; set-only codes become `sourceOnly` identities.
- `Nº Sets` is a validation input; runtime set counts are derived from memberships.
- Identical inputs, overrides, and explicit generation timestamp produce byte-identical JSON and audit output.
- Use Python 3.9-compatible syntax.
- Tests-first is limited to parsers, reconciliation, and validators because silent catalog corruption is the concrete technical risk.

---

## File map

```text
.gitignore                                      generated/local exclusions
requirements-catalog.txt                       pinned importer dependency
catalog/schema/catalog.schema.json             runtime JSON contract
catalog/overrides/corrections.json             reviewed source corrections
catalog/generated/catalog.json                 app-ready catalog
catalog/generated/audit.md                     import audit
tools/catalog/model.py                          typed source/runtime records
tools/catalog/xlsx_importer.py                  XLSX XML/style parser
tools/catalog/pdf_importer.py                   PDF table/row parser
tools/catalog/reconcile.py                      identity resolution and graph assembly
tools/catalog/validate.py                       integrity errors and warnings
tools/catalog/generate.py                       CLI and deterministic serialization
tools/catalog/tests/                            focused unit/integration tests
```

### Task 1: Catalog model and JSON contract

**Files:**
- Create: `.gitignore`
- Create: `requirements-catalog.txt`
- Create: `catalog/schema/catalog.schema.json`
- Create: `tools/catalog/__init__.py`
- Create: `tools/catalog/model.py`
- Create: `tools/catalog/tests/__init__.py`
- Create: `tools/catalog/tests/test_model.py`

**Interfaces:**
- Consumes: no project code.
- Produces: `MarkerSystem`, `ReviewStatus`, `MatchQuality`, `SourceLocator`, `MarkerIdentity`, `OhuhuColor`, `ColorMatch`, `MarkerSet`, `MarkerSetMembership`, `CatalogMetadata`, `Catalog`, and `Catalog.to_dict()`.

- [ ] **Step 1: Add exclusions and pin the parser dependency**

```gitignore
.DS_Store
.venv/
__pycache__/
*.pyc
catalog/local/
```

```text
pdfplumber==0.11.8
```

- [ ] **Step 2: Write the serialization test**

```python
# tools/catalog/tests/test_model.py
import unittest

from tools.catalog.model import Catalog, CatalogMetadata, MarkerIdentity, MarkerSystem, ReviewStatus


class CatalogModelTest(unittest.TestCase):
    def test_serializes_camel_case_keys_and_enum_values(self):
        catalog = Catalog(
            metadata=CatalogMetadata(1, "1.0.0", "2026-08-23T00:00:00Z", []),
            markers=[MarkerIdentity(
                id="copic:b00",
                system=MarkerSystem.COPIC,
                code="B00",
                name="Frost Blue",
                review_status=ReviewStatus.IMPORTED,
                source_only=False,
            )],
            ohuhu_colors=[],
            matches=[],
            marker_sets=[],
            set_memberships=[],
        )
        payload = catalog.to_dict()
        self.assertEqual(payload["metadata"]["schemaVersion"], 1)
        self.assertEqual(payload["markers"][0]["system"], "copic")
        self.assertEqual(payload["markers"][0]["reviewStatus"], "imported")
        self.assertFalse(payload["markers"][0]["sourceOnly"])


if __name__ == "__main__":
    unittest.main()
```

- [ ] **Step 3: Run the test and verify the missing module failure**

Run: `python3 -m unittest tools.catalog.tests.test_model -v`  
Expected: `ERROR` importing `tools.catalog.model`.

- [ ] **Step 4: Implement immutable domain records**

```python
# tools/catalog/model.py
from dataclasses import asdict, dataclass, field
from enum import Enum
from typing import Any, Dict, List, Optional


class MarkerSystem(str, Enum):
    OHUHU_CURRENT = "ohuhu_current"
    OHUHU_FORMER = "ohuhu_former"
    COPIC = "copic"


class ReviewStatus(str, Enum):
    IMPORTED = "imported"
    VERIFIED = "verified"
    NEEDS_REVIEW = "needs_review"


class MatchQuality(str, Enum):
    UNSPECIFIED = "unspecified"
    APPROXIMATE = "approximate"


@dataclass(frozen=True)
class SourceLocator:
    document: str
    page: Optional[int] = None
    row: Optional[int] = None


@dataclass(frozen=True)
class MarkerIdentity:
    id: str
    system: MarkerSystem
    code: str
    name: Optional[str]
    review_status: ReviewStatus
    source_only: bool


@dataclass(frozen=True)
class Rgb:
    red: int
    green: int
    blue: int

    def as_tuple(self):
        return (self.red, self.green, self.blue)


@dataclass(frozen=True)
class Cmyk:
    cyan: int
    magenta: int
    yellow: int
    black: int


@dataclass(frozen=True)
class OhuhuColor:
    id: str
    current_marker_id: str
    former_marker_id: str
    hex: str
    rgb: Rgb
    cmyk: Cmyk
    brightness: float
    review_status: ReviewStatus


@dataclass(frozen=True)
class ColorMatch:
    id: str
    source_marker_id: str
    target_marker_id: str
    quality: MatchQuality
    source: SourceLocator
    review_status: ReviewStatus
    note: Optional[str] = None


@dataclass(frozen=True)
class MarkerSet:
    id: str
    name: str
    expected_size: int


@dataclass(frozen=True)
class MarkerSetMembership:
    marker_id: str
    set_id: str


@dataclass(frozen=True)
class CatalogMetadata:
    schema_version: int
    catalog_version: str
    generated_at: str
    source_summaries: List[Dict[str, Any]]


@dataclass(frozen=True)
class Catalog:
    metadata: CatalogMetadata
    markers: List[MarkerIdentity] = field(default_factory=list)
    ohuhu_colors: List[OhuhuColor] = field(default_factory=list)
    matches: List[ColorMatch] = field(default_factory=list)
    marker_sets: List[MarkerSet] = field(default_factory=list)
    set_memberships: List[MarkerSetMembership] = field(default_factory=list)

    def to_dict(self):
        return _json_value(self)


def _camel(name):
    head, *tail = name.split("_")
    return head + "".join(part.capitalize() for part in tail)


def _json_value(value):
    if isinstance(value, Enum):
        return value.value
    if hasattr(value, "__dataclass_fields__"):
        return {_camel(key): _json_value(item) for key, item in asdict(value).items()}
    if isinstance(value, list):
        return [_json_value(item) for item in value]
    if isinstance(value, dict):
        return {key: _json_value(item) for key, item in value.items()}
    return value
```

- [ ] **Step 5: Define the same required fields in JSON Schema**

Create `catalog/schema/catalog.schema.json` using JSON Schema 2020-12. Require `metadata`, `markers`, `ohuhuColors`, `matches`, `markerSets`, and `setMemberships`; disallow additional properties; encode the three systems, three review states, two qualities, positive expected set sizes, HEX pattern `^#[0-9A-F]{6}$`, RGB range `0..255`, and CMYK range `0..100`.

- [ ] **Step 6: Verify and commit the model**

Run: `python3 -m unittest tools.catalog.tests.test_model -v`  
Expected: one passing test.

```bash
git add .gitignore requirements-catalog.txt catalog/schema tools/catalog
git commit -m "feat: define offline catalog model"
```

### Task 2: XLSX importer and color checks

**Files:**
- Create: `tools/catalog/xlsx_importer.py`
- Create: `tools/catalog/tests/test_xlsx_importer.py`

**Interfaces:**
- Consumes: `Rgb`, `Cmyk`, and `SourceLocator`.
- Produces: `SpreadsheetColorRow`, `SpreadsheetSet`, `SpreadsheetSetMembership`, `SpreadsheetImport`, and `import_spreadsheet(path: Path) -> SpreadsheetImport`.

- [ ] **Step 1: Write integration tests against the supplied workbook**

```python
# tools/catalog/tests/test_xlsx_importer.py
import unittest
from pathlib import Path

from tools.catalog.xlsx_importer import import_spreadsheet

SOURCE = Path("/Users/jesstoselli/Library/CloudStorage/GoogleDrive-jfamedeiros@gmail.com/My Drive/Coloring/Ohuhu_341_Honolulu_OldAndNewCodes_with_sets.xlsx")


@unittest.skipUnless(SOURCE.exists(), "local source workbook unavailable")
class SpreadsheetImporterTest(unittest.TestCase):
    def test_imports_341_unique_complete_colors(self):
        imported = import_spreadsheet(SOURCE)
        self.assertEqual(len(imported.rows), 341)
        self.assertEqual(len({row.current_code for row in imported.rows}), 341)
        self.assertEqual(len({row.former_code for row in imported.rows}), 341)
        self.assertEqual(imported.rows[0].hex, "#1E2028")
        self.assertEqual(imported.rows[0].rgb.as_tuple(), (30, 32, 40))

    def test_reports_e47_swatch_mismatch_without_replacing_hex(self):
        imported = import_spreadsheet(SOURCE)
        camel = next(row for row in imported.rows if row.current_code == "E47")
        self.assertEqual(camel.hex, "#D6B694")
        self.assertIn("spreadsheet-swatch-mismatch:E47", imported.warnings)

    def test_imports_validated_normalized_set_map(self):
        imported = import_spreadsheet(SOURCE)
        self.assertEqual(len(imported.marker_sets), 15)
        self.assertEqual(len(imported.set_memberships), 1408)
        self.assertEqual(len(set(imported.set_memberships)), 1408)
        self.assertEqual({"E111", "YR05", "YR56"}, set(imported.set_only_current_codes))
```

- [ ] **Step 2: Verify the importer does not exist**

Run: `python3 -m unittest tools.catalog.tests.test_xlsx_importer -v`  
Expected: import error for `xlsx_importer`.

- [ ] **Step 3: Implement ZIP/XML and style parsing**

```python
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


def import_spreadsheet(path: Path) -> SpreadsheetImport:
    """Read shared strings, sheet1 cells, and cell fill styles from XLSX ZIP XML."""
```

Use `zipfile.ZipFile` and `xml.etree.ElementTree`. Resolve workbook relationships by sheet name. Parse `Marcadores!A:K`, column F's style through `cellXfs.fillId -> fills.patternFill.fgColor.rgb`, `Sets!A:R`, `Mapa por set!A:B`, and `Controle Sets!A:D`. Parse tuple strings with strict regular expressions. Reject missing color cells and malformed color data with the Excel row in the error. Fail when a set status is not `OK`, a membership pair repeats, the normalized map disagrees with the `Sim` matrix, a declared set size differs from extracted membership count, or `Nº Sets` differs from the normalized map. Warn on the 320/341 title disagreement, repeated names, each swatch mismatch, and the three set-only current codes.

- [ ] **Step 4: Verify and commit the XLSX importer**

Run: `python3 -m unittest tools.catalog.tests.test_xlsx_importer -v`  
Expected: three passing tests and no modified source file.

```bash
git add tools/catalog/xlsx_importer.py tools/catalog/tests/test_xlsx_importer.py
git commit -m "feat: import Ohuhu spreadsheet catalog"
```

### Task 3: Direction-preserving PDF importer

**Files:**
- Create: `tools/catalog/pdf_importer.py`
- Create: `tools/catalog/tests/test_pdf_importer.py`

**Interfaces:**
- Consumes: `MatchQuality`, `MarkerSystem`, and `SourceLocator`.
- Produces: `PdfMarkerRow`, `PdfMatchRow`, `PdfImport`, `parse_marker_cell()`, `parse_match_codes()`, and `import_pdf(path: Path) -> PdfImport`.

- [ ] **Step 1: Write tests for stars, slashes, extraction repairs, and audited counts**

```python
# tools/catalog/tests/test_pdf_importer.py
import unittest
from pathlib import Path

from tools.catalog.model import MatchQuality, MarkerSystem
from tools.catalog.pdf_importer import import_pdf, parse_marker_cell, parse_match_codes

SOURCE = Path("/Users/jesstoselli/Downloads/854428952-Copic-Ohuhu-Honolulu-Cross-Reference.pdf")


class PdfCellParserTest(unittest.TestCase):
    def test_parses_star_as_approximate(self):
        marker = parse_marker_cell("*YR95 Burnt Sienna", MarkerSystem.OHUHU_FORMER)
        self.assertEqual((marker.code, marker.name), ("YR95", "Burnt Sienna"))
        self.assertEqual(marker.quality, MatchQuality.APPROXIMATE)

    def test_splits_multiple_targets(self):
        self.assertEqual(parse_match_codes("E77/E79"), ["E77", "E79"])
        self.assertEqual(parse_match_codes("B00 / B01"), ["B00", "B01"])

    def test_repairs_wrapped_yr65_cell(self):
        marker = parse_marker_cell("Skin YR65 Atoll", MarkerSystem.COPIC)
        self.assertEqual((marker.code, marker.name), ("YR65", "Atoll"))


@unittest.skipUnless(SOURCE.exists(), "local source PDF unavailable")
class PdfImporterIntegrationTest(unittest.TestCase):
    def test_preserves_both_directional_tables(self):
        imported = import_pdf(SOURCE)
        self.assertEqual(len(imported.copic_markers), 358)
        self.assertEqual(len(imported.ohuhu_markers), 365)
        self.assertEqual(len(imported.copic_to_ohuhu), 367)
        self.assertEqual(len(imported.ohuhu_to_copic), 281)
        self.assertEqual(sum(row.quality == MatchQuality.APPROXIMATE for row in imported.ohuhu_markers), 22)
```

- [ ] **Step 2: Verify the importer does not exist**

Run: `python3 -m unittest tools.catalog.tests.test_pdf_importer -v`  
Expected: import error for `pdf_importer`.

- [ ] **Step 3: Implement the four-column table parser**

```python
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
```

Use `pdfplumber.open()`, `page.extract_tables()`, and the physical columns `[Copic marker, Ohuhu target, Ohuhu marker, Copic target]`. Normalize newlines, ignore headings/page numbers/footnote, repair `BG15.Aqua` to `BG15` + `Aqua`, and repair `Skin YR65 Atoll` to `YR65` + `Atoll`. Record each repair as a warning. Expand each slash-separated target into a directed edge. Do not create reverse edges.

- [ ] **Step 4: Verify and commit the PDF importer**

Run: `python3 -m unittest tools.catalog.tests.test_pdf_importer -v`  
Expected: all tests pass with the four audited counts.

```bash
git add tools/catalog/pdf_importer.py tools/catalog/tests/test_pdf_importer.py
git commit -m "feat: import directional marker references"
```

### Task 4: Reconciliation and correction layer

**Files:**
- Create: `catalog/overrides/corrections.json`
- Create: `tools/catalog/reconcile.py`
- Create: `tools/catalog/tests/fixtures.py`
- Create: `tools/catalog/tests/test_reconcile.py`

**Interfaces:**
- Consumes: `SpreadsheetImport`, `PdfImport`, and catalog records.
- Produces: `ReconciliationResult`, `marker_id()`, `color_id()`, and `reconcile()`.

- [ ] **Step 1: Write graph behavior tests**

```python
# tools/catalog/tests/test_reconcile.py
import unittest

from tools.catalog.model import MarkerSystem
from tools.catalog.tests.fixtures import reconcile_fixture


class ReconciliationTest(unittest.TestCase):
    def test_does_not_infer_reverse_match(self):
        result = reconcile_fixture(copic_to_ohuhu=[("B00", "B030")])
        edges = {(edge.source_marker_id, edge.target_marker_id) for edge in result.catalog.matches}
        self.assertIn(("copic:b00", "ohuhu_former:b030"), edges)
        self.assertNotIn(("ohuhu_former:b030", "copic:b00"), edges)

    def test_creates_source_only_marker_for_unknown_target(self):
        result = reconcile_fixture(copic_to_ohuhu=[("B29", "B390")])
        marker = next(item for item in result.catalog.markers if item.id == "ohuhu_former:b390")
        self.assertTrue(marker.source_only)
        self.assertEqual(marker.review_status.value, "needs_review")

    def test_same_code_remains_distinct_across_systems(self):
        result = reconcile_fixture(spreadsheet_codes=[("120", "120")], copic_markers=[("120", "Example")])
        systems = {item.system for item in result.catalog.markers if item.code == "120"}
        self.assertEqual(systems, {MarkerSystem.OHUHU_CURRENT, MarkerSystem.OHUHU_FORMER, MarkerSystem.COPIC})

    def test_set_only_code_keeps_membership_without_color(self):
        result = reconcile_fixture(set_only_memberships=[("E111", "104 Colors")])
        marker = next(item for item in result.catalog.markers if item.id == "ohuhu_current:e111")
        self.assertTrue(marker.source_only)
        self.assertFalse(any(color.current_marker_id == marker.id for color in result.catalog.ohuhu_colors))
        self.assertIn(
            ("ohuhu_current:e111", "set:104-colors"),
            {(item.marker_id, item.set_id) for item in result.catalog.set_memberships},
        )
```

- [ ] **Step 2: Verify reconciliation does not exist**

Run: `python3 -m unittest tools.catalog.tests.test_reconcile -v`  
Expected: import error for `reconcile`.

- [ ] **Step 3: Create reviewed correction records**

```json
{
  "schemaVersion": 1,
  "corrections": [
    {
      "source": "spreadsheet",
      "locator": "Marcadores!F96",
      "field": "swatchHex",
      "original": "#E4A681",
      "replacement": "#D6B694",
      "reason": "The fill duplicates the preceding row and disagrees with the row's internally consistent HEX and RGB values."
    },
    {
      "source": "pdf",
      "locator": "page 3 Copic-to-Ohuhu N6",
      "field": "targetCode",
      "original": "CG1104",
      "replacement": "CGII04",
      "reason": "The extracted code is a typography ambiguity and CGII04 exists in the former-code inventory."
    }
  ]
}
```

Do not correct spelling disagreements without manual confirmation.

- [ ] **Step 4: Implement stable IDs and graph assembly**

```python
@dataclass(frozen=True)
class ReconciliationResult:
    catalog: Catalog
    warnings: List[str]
    corrections_applied: List[Dict[str, str]]


def marker_id(system, code):
    return "%s:%s" % (system.value, normalize_code(code).lower())


def color_id(current_code):
    return "ohuhu_color:%s" % normalize_code(current_code).lower()


def set_id(name):
    slug = re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")
    return "set:%s" % slug
```

Create two identities and one `OhuhuColor` per spreadsheet color row. Add PDF inventories, match-only endpoints, and set-only current codes as identities. Create stable `MarkerSet` IDs from names and `MarkerSetMembership` pairs targeting current-code identities. Merge a PDF name only when the primary identity lacks one; otherwise warn on normalized disagreement. Source-only identities use `needs_review`. Deduplicate exact duplicate edges by stable edge ID but preserve provenance in the audit. Put `reconcile_fixture()`, `make_valid_catalog()`, and `make_valid_reconciliation()` in the test-only `fixtures.py`; production code must not expose fixture builders.

- [ ] **Step 5: Verify and commit reconciliation**

Run: `python3 -m unittest tools.catalog.tests.test_reconcile -v`  
Expected: all four graph tests pass.

```bash
git add catalog/overrides tools/catalog/reconcile.py tools/catalog/tests/test_reconcile.py
git commit -m "feat: reconcile marker identities and matches"
```

### Task 5: Validation, deterministic generation, and audit

**Files:**
- Create: `tools/catalog/validate.py`
- Create: `tools/catalog/generate.py`
- Modify: `tools/catalog/tests/fixtures.py`
- Create: `tools/catalog/tests/test_validate.py`
- Create: `tools/catalog/tests/test_generate.py`
- Create: `catalog/generated/catalog.json`
- Create: `catalog/generated/audit.md`

**Interfaces:**
- Consumes: importers, `reconcile()`, and `Catalog`.
- Produces: `ValidationReport`, `validate_catalog()`, `write_outputs()`, and CLI `python3 -m tools.catalog.generate`.

- [ ] **Step 1: Write blocking validator tests**

```python
# tools/catalog/tests/test_validate.py
import unittest

from tools.catalog.tests.fixtures import make_valid_catalog
from tools.catalog.validate import validate_catalog


class ValidatorTest(unittest.TestCase):
    def test_rejects_dangling_target(self):
        report = validate_catalog(make_valid_catalog(target_marker_id="ohuhu_former:missing"))
        self.assertIn("dangling-target:ohuhu_former:missing", report.errors)

    def test_rejects_hex_rgb_disagreement(self):
        report = validate_catalog(make_valid_catalog(hex="#000000", rgb=(255, 255, 255)))
        self.assertIn("hex-rgb-mismatch:ohuhu_color:b015", report.errors)

    def test_rejects_set_size_disagreement(self):
        report = validate_catalog(make_valid_catalog(expected_set_size=2, membership_count=1))
        self.assertIn("set-size-mismatch:set:test:2:1", report.errors)
```

Extend `tools/catalog/tests/fixtures.py` with `make_valid_catalog()` and `make_valid_reconciliation()` factories used by validator/generator tests.

- [ ] **Step 2: Write the determinism test**

```python
# tools/catalog/tests/test_generate.py
import tempfile
import unittest
from pathlib import Path

from tools.catalog.generate import write_outputs
from tools.catalog.tests.fixtures import make_valid_reconciliation


class GeneratorTest(unittest.TestCase):
    def test_same_input_writes_byte_identical_outputs(self):
        result = make_valid_reconciliation()
        with tempfile.TemporaryDirectory() as first, tempfile.TemporaryDirectory() as second:
            write_outputs(result, Path(first))
            write_outputs(result, Path(second))
            self.assertEqual((Path(first) / "catalog.json").read_bytes(), (Path(second) / "catalog.json").read_bytes())
            self.assertEqual((Path(first) / "audit.md").read_bytes(), (Path(second) / "audit.md").read_bytes())
```

- [ ] **Step 3: Verify validator and generator are missing**

Run: `python3 -m unittest tools.catalog.tests.test_validate tools.catalog.tests.test_generate -v`  
Expected: import errors for missing validator/generator functions.

- [ ] **Step 4: Implement validation and stable serialization**

```python
@dataclass(frozen=True)
class ValidationReport:
    errors: List[str]
    warnings: List[str]

    @property
    def is_valid(self):
        return not self.errors
```

Validate unique IDs, unique `(system, normalized code)` pairs, color ranges, HEX/RGB equality, brightness tolerance `1e-9`, match endpoints, source locators, unique set IDs, unique marker/set pairs, membership endpoints, expected set sizes, schema version `1`, and non-empty correction reasons. Sort every collection by stable ID and write `json.dumps(..., ensure_ascii=False, indent=2, sort_keys=True)` with one trailing newline.

The audit includes counts, blocking errors, categorized warnings, corrections, source-only identities, blank mappings, non-reciprocal edge counts, all 15 set sizes, the 1,408 membership count, and the three set-only codes. Do not copy full source tables into it.

- [ ] **Step 5: Implement an explicit CLI**

```python
def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--xlsx", type=Path, required=True)
    parser.add_argument("--pdf", type=Path, required=True)
    parser.add_argument("--corrections", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--catalog-version", required=True)
    parser.add_argument("--generated-at", required=True)
    args = parser.parse_args()
    # import -> reconcile -> validate -> atomically write both outputs
```

Exit `0` after both files are written. Exit `2` on validation errors and do not leave partial outputs.

- [ ] **Step 6: Run all catalog tests**

Run: `python3 -m unittest discover -s tools/catalog/tests -v`  
Expected: every model, importer, graph, validation, and generator test passes.

- [ ] **Step 7: Generate the real catalog**

```bash
python3 -m tools.catalog.generate \
  --xlsx "/Users/jesstoselli/Library/CloudStorage/GoogleDrive-jfamedeiros@gmail.com/My Drive/Coloring/Ohuhu_341_Honolulu_OldAndNewCodes_with_sets.xlsx" \
  --pdf "/Users/jesstoselli/Downloads/854428952-Copic-Ohuhu-Honolulu-Cross-Reference.pdf" \
  --corrections catalog/overrides/corrections.json \
  --output catalog/generated \
  --catalog-version 1.0.0 \
  --generated-at 2026-08-23T00:00:00Z
```

Expected audit facts: 341 spreadsheet colors, 15 sets, 1,408 unique memberships, 344 current-code identities after adding `E111`, `YR05`, and `YR56`, 358 Copic PDF entries, 365 Ohuhu PDF entries, 367 Copic-to-Ohuhu edges, 281 Ohuhu-to-Copic edges, 22 starred entries, and zero blocking errors/dangling endpoints.

- [ ] **Step 8: Verify deterministic regeneration**

Run the generator twice with the exact command above and compare:

```bash
shasum -a 256 catalog/generated/catalog.json catalog/generated/audit.md
```

Expected: both hashes are unchanged after the second generation.

- [ ] **Step 9: Inspect and commit generated data without raw sources**

```bash
python3 -m json.tool catalog/generated/catalog.json >/dev/null
sed -n '1,240p' catalog/generated/audit.md
git status --short
git add tools/catalog catalog/schema catalog/overrides catalog/generated
git commit -m "feat: generate validated offline marker catalog"
```

Expected: JSON parses, warnings are documented, and no XLSX/PDF appears in Git.

## Completion check

```bash
python3 -m unittest discover -s tools/catalog/tests -v
python3 -m json.tool catalog/generated/catalog.json >/dev/null
git diff --check
git status --short
```

Expected: all tests pass, JSON parses, diff check is clean, and the worktree is clean.
