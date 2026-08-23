import unittest
from pathlib import Path

from tools.catalog.model import MatchQuality, MarkerSystem
from tools.catalog.pdf_importer import import_pdf, parse_marker_cell, parse_match_codes


SOURCE = Path(
    "/Users/jesstoselli/Downloads/"
    "854428952-Copic-Ohuhu-Honolulu-Cross-Reference.pdf"
)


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
        self.assertEqual(
            sum(row.quality == MatchQuality.APPROXIMATE for row in imported.ohuhu_markers),
            22,
        )


if __name__ == "__main__":
    unittest.main()
