import unittest

from tools.catalog.tests.fixtures import make_valid_catalog
from tools.catalog.validate import validate_catalog


class ValidatorTest(unittest.TestCase):
    def test_rejects_dangling_target(self):
        report = validate_catalog(
            make_valid_catalog(target_marker_id="ohuhu_former:missing")
        )
        self.assertIn("dangling-target:ohuhu_former:missing", report.errors)

    def test_rejects_hex_rgb_disagreement(self):
        report = validate_catalog(
            make_valid_catalog(hex="#000000", rgb=(255, 255, 255))
        )
        self.assertIn("hex-rgb-mismatch:ohuhu_color:b03", report.errors)

    def test_rejects_set_size_disagreement(self):
        report = validate_catalog(
            make_valid_catalog(expected_set_size=2, membership_count=1)
        )
        self.assertIn("set-size-mismatch:set:test:2:1", report.errors)


if __name__ == "__main__":
    unittest.main()
