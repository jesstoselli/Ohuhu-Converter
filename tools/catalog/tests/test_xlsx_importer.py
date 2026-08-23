import unittest
from pathlib import Path

from tools.catalog.xlsx_importer import import_spreadsheet


SOURCE = Path(
    "/Users/jesstoselli/Library/CloudStorage/GoogleDrive-jfamedeiros@gmail.com/"
    "My Drive/Coloring/Ohuhu_341_Honolulu_OldAndNewCodes_with_sets.xlsx"
)


@unittest.skipUnless(SOURCE.exists(), "local source workbook unavailable")
class SpreadsheetImporterTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.imported = import_spreadsheet(SOURCE)

    def test_imports_341_unique_complete_colors(self):
        imported = self.imported
        self.assertEqual(len(imported.rows), 341)
        self.assertEqual(len({row.current_code for row in imported.rows}), 341)
        self.assertEqual(len({row.former_code for row in imported.rows}), 341)
        self.assertEqual(imported.rows[0].hex, "#1E2028")
        self.assertEqual(imported.rows[0].rgb.as_tuple(), (30, 32, 40))

    def test_reports_e47_swatch_mismatch_without_replacing_hex(self):
        camel = next(row for row in self.imported.rows if row.current_code == "E47")
        self.assertEqual(camel.hex, "#D6B694")
        self.assertIn("spreadsheet-swatch-mismatch:E47", self.imported.warnings)

    def test_imports_validated_normalized_set_map(self):
        imported = self.imported
        self.assertEqual(len(imported.marker_sets), 15)
        self.assertEqual(len(imported.set_memberships), 1408)
        self.assertEqual(len(set(imported.set_memberships)), 1408)
        self.assertEqual({"E111", "YR05", "YR56"}, set(imported.set_only_current_codes))


if __name__ == "__main__":
    unittest.main()
