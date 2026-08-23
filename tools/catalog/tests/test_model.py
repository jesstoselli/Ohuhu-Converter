import unittest

from tools.catalog.model import (
    Catalog,
    CatalogMetadata,
    MarkerIdentity,
    MarkerSet,
    MarkerSetMembership,
    MarkerSystem,
    ReviewStatus,
)


class CatalogModelTest(unittest.TestCase):
    def test_serializes_camel_case_keys_and_enum_values(self):
        catalog = Catalog(
            metadata=CatalogMetadata(1, "1.0.0", "2026-08-23T00:00:00Z", []),
            markers=[
                MarkerIdentity(
                    id="copic:b00",
                    system=MarkerSystem.COPIC,
                    code="B00",
                    name="Frost Blue",
                    review_status=ReviewStatus.IMPORTED,
                    source_only=False,
                )
            ],
            marker_sets=[MarkerSet("set:320-colors", "320 Colors", 320)],
            set_memberships=[
                MarkerSetMembership("ohuhu_current:b03", "set:320-colors")
            ],
        )

        payload = catalog.to_dict()

        self.assertEqual(payload["metadata"]["schemaVersion"], 1)
        self.assertEqual(payload["markers"][0]["system"], "copic")
        self.assertEqual(payload["markers"][0]["reviewStatus"], "imported")
        self.assertFalse(payload["markers"][0]["sourceOnly"])
        self.assertEqual(payload["markerSets"][0]["expectedSize"], 320)
        self.assertEqual(payload["setMemberships"][0]["markerId"], "ohuhu_current:b03")


if __name__ == "__main__":
    unittest.main()
