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
            self.assertEqual(
                (Path(first) / "catalog.json").read_bytes(),
                (Path(second) / "catalog.json").read_bytes(),
            )
            self.assertEqual(
                (Path(first) / "audit.md").read_bytes(),
                (Path(second) / "audit.md").read_bytes(),
            )


if __name__ == "__main__":
    unittest.main()
