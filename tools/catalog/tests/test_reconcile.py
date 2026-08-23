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
        result = reconcile_fixture(
            spreadsheet_codes=[("120", "120")],
            copic_markers=[("120", "Example")],
        )
        systems = {item.system for item in result.catalog.markers if item.code == "120"}
        self.assertEqual(
            systems,
            {MarkerSystem.OHUHU_CURRENT, MarkerSystem.OHUHU_FORMER, MarkerSystem.COPIC},
        )

    def test_set_only_code_keeps_membership_without_color(self):
        result = reconcile_fixture(set_only_memberships=[("E111", "104 Colors")])
        marker = next(item for item in result.catalog.markers if item.id == "ohuhu_current:e111")
        self.assertTrue(marker.source_only)
        self.assertFalse(
            any(color.current_marker_id == marker.id for color in result.catalog.ohuhu_colors)
        )
        self.assertIn(
            ("ohuhu_current:e111", "set:104-colors"),
            {(item.marker_id, item.set_id) for item in result.catalog.set_memberships},
        )


if __name__ == "__main__":
    unittest.main()
