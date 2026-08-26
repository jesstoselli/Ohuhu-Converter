# Ohuhu Converter

A community-driven, fully offline app for looking up current Ohuhu Honolulu codes, former codes, and directional Copic references. Its Compose Multiplatform interface is shared between Android and iOS.

Catalog version `1.0.1` includes:

- 344 Ohuhu colors with HEX, RGB, CMYK, and brightness values;
- 1,076 marker identities across the three code systems;
- 648 directional references between Copic and Ohuhu;
- 15 Ohuhu sets and 1,408 marker-to-set memberships.

References imported from the PDF preserve the source direction. The app does not automatically create reverse equivalences or invent swatches for Copic markers.

## Project structure

- `androidApp/`: Android host;
- `iosApp/`: Xcode/iOS host;
- `shared/`: shared UI, domain, search, and catalog code;
- `catalog/generated/`: canonical JSON and audit report;
- `tools/catalog/`: deterministic importers and validations;
- `catalog/overrides/`: explicit, documented corrections.

The `:shared:syncCatalog` task copies the JSON into the app resources. The app declares no internet permission.

## Generate the catalog

Install the PDF importer dependency:

```bash
python3 -m pip install -r requirements-catalog.txt
```

Then run:

```bash
python3 -m tools.catalog.generate \
  --xlsx "/path/to/Ohuhu_341_Honolulu_OldAndNewCodes_with_sets_completed.xlsx" \
  --pdf "/path/to/854428952-Copic-Ohuhu-Honolulu-Cross-Reference.pdf" \
  --corrections catalog/overrides/corrections.json \
  --output catalog/generated \
  --catalog-version 1.0.1 \
  --generated-at 2026-08-26T00:00:00Z
```

Validate the catalog pipeline independently with:

```bash
python3 -m unittest discover -s tools/catalog/tests -v
```

## Build and test

The project requires JDK 21, Android SDK 36, and Xcode for the iOS target. If the Android SDK is not configured globally, set `ANDROID_HOME` only in your local environment.

```bash
./gradlew :shared:allTests :androidApp:assembleDebug
```

To run the iOS app, open `iosApp/iosApp.xcodeproj` in Xcode. The debug APK is generated at `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Roadmap

The MVP, palette generator, favorite palettes, and set navigation are complete. Implemented milestones and future directions are recorded in the [project roadmap](ROADMAP.md).

This is an unofficial project and is not affiliated with Ohuhu or Copic.
