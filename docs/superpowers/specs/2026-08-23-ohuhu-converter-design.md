# Ohuhu Converter - Product and Technical Design

**Status:** Approved in conversation; awaiting review of this written specification  
**Date:** 2026-08-23  
**Working name:** Ohuhu Converter  
**Platforms:** Android and iOS  

## 1. Product summary

Ohuhu Converter is an offline community reference app for finding equivalent marker identifiers across three code systems:

- Ohuhu Honolulu current code and name;
- Ohuhu Honolulu former code and name;
- Copic Sketch code and name.

The app favors trustworthy presentation over pretending that every conversion is exact. It preserves the direction of source mappings, shows multiple candidates when present, labels explicitly approximate matches, and exposes uncertain imported data for review.

The product is an independent community project and must display a concise "unofficial" disclaimer. The working name may change before store publication if a less brand-dependent name is preferred.

## 2. Goals

- Find a marker by any known code or color name.
- Show the current and former Ohuhu identity for the same physical color.
- Show source-backed Copic-to-Ohuhu and Ohuhu-to-Copic references without inventing reciprocal mappings.
- Work completely offline after installation.
- Feel polished and approachable on Android and iOS with one shared Compose UI.
- Show which commercial Ohuhu sets contain each current-code marker.
- Keep set data normalized so a later release can filter and browse by set without changing the catalog contract.

## 3. Version 1 scope

### Included

- Android and iOS applications built with Compose Multiplatform.
- A bundled, versioned catalog.
- Universal search by code or name.
- Results grouped by code system when an input is ambiguous.
- Ohuhu color details, including current and former identifiers, HEX, RGB, CMYK, brightness, and a digital swatch.
- Directional Copic references with multiple candidates when present.
- Visible labels for explicit approximations and records needing review.
- Copy actions for codes and color values.
- A detail section showing the number and names of sets containing the selected Ohuhu marker.
- Light and dark color schemes based on a restrained beige/espresso identity.
- Automated catalog validation and shared logic tests.

### Excluded

- Accounts, backend services, analytics, advertising, and network access.
- Collection tracking, favorites, history, notes, and owned-marker status.
- Filtering/browsing by set and set completion.
- Community submissions or remote catalog updates.
- Web and desktop targets.
- Camera, barcode, or color sampling.
- Automatic color-distance matching not present in the source material.

Set membership is included in version 1 as a separate many-to-many concept. Version 1 displays it only on marker details; filtering and browsing by set are deferred.

## 4. Source audit and trust rules

The updated spreadsheet contains 341 Ohuhu color rows with unique current and former codes. Its HEX, RGB, brightness, and CMYK values are internally consistent. It also defines 15 sets and 1,408 unique marker-to-set memberships. Every one of the 341 colors belongs to at least one set, and every declared set size matches its extracted membership count. Known issues include:

- the workbook title says "320 Colors" although the table has 341 colors;
- the swatch for `E47` / former code `YR209` uses the preceding row's fill instead of its own HEX value;
- some former color names repeat across distinct codes;
- several names contain likely spelling errors;
- set membership includes current codes `E111`, `YR05`, and `YR56`, which have no corresponding color record, name, or HEX value.

The PDF contains 358 Copic entries and 365 Ohuhu entries. Its two halves are directional reference lists, not a single reversible equivalence table. The source includes one-to-many mappings, explicit closest-match markers, blank matches, non-reciprocal recommendations, and a small number of suspicious references.

Import policy:

1. Preserve raw imported values and provenance.
2. Never infer the reverse of a directional mapping.
3. Do not label an unmarked match as exact; use `unspecified` unless the source explicitly states quality.
4. Apply corrections through a separate, reviewed overrides file.
5. Retain the original value and correction reason in the generated audit report.
6. Do not include raw source documents in the public repository until their redistribution terms are confirmed.

## 5. Experience design

### 5.1 Navigation

Version 1 uses a small navigation model:

1. **Search:** landing state, query input, and grouped results.
2. **Color detail:** complete Ohuhu identity and related Copic references, or a Copic identity with directional Ohuhu references.
3. **About:** data limitations, source attribution, unofficial-project notice, catalog version, and app version.

Search state remains available when returning from a detail screen. No persistent search history is stored.

### 5.2 Search behavior

- A single field accepts current Ohuhu codes, former Ohuhu codes, Copic codes, and color names.
- Code matching ignores letter case and surrounding whitespace while preserving meaningful characters.
- Exact code matches rank first.
- Name prefix matches rank before name substring matches.
- Results are deterministic; version 1 does not use fuzzy edit-distance matching.
- If the same normalized code exists in different systems, each possibility appears under its own system heading.
- The app does not guess the intended brand or nomenclature.
- An empty query shows short examples of supported searches rather than an empty result list.
- A query with no result suggests checking the code system or trying part of the color name.

### 5.3 Result and detail presentation

An Ohuhu detail presents:

- digital swatch;
- current code and name;
- former code and name;
- HEX, RGB, CMYK, and brightness;
- Copic references divided by source direction;
- a `Disponível em N sets` section listing every containing set;
- quality and review badges;
- short data limitations when relevant.

A Copic detail presents its code and name plus only source-backed Ohuhu references. The app does not fabricate a Copic swatch because the supplied PDF does not provide Copic color values. A source-only marker identity may be shown without a linked Ohuhu color when the PDF contains a code that is absent from the 341-color spreadsheet.

Copy actions use explicit icons and accessibility labels. A copied value produces brief, platform-appropriate confirmation.

### 5.4 Visual identity

The visual concept is an organized artist's desk: warm paper, graphite-like typography, restrained controls, and the selected marker color as the only vivid element.

Light palette:

- Paper: `#E8E0D2`
- Vellum surface: `#F7F3EB`
- Charcoal text: `#292622`
- Taupe secondary text: `#756B60`
- Rule/divider: `#C9BDAA`

Dark palette:

- Espresso background: `#1E1B18`
- Dark paper surface: `#29251F`
- Warm primary text: `#F3EBDD`
- Muted text: `#B6AA99`
- Rule/divider: `#4B4339`

The dynamic marker swatch is the accent color in both themes. Controls do not use Android dynamic color because the product identity should remain consistent across platforms.

Typography roles:

- Bricolage Grotesque for the wordmark and restrained headings;
- Source Sans 3 for interface and explanatory text;
- JetBrains Mono for marker codes and numeric color values.

The signature element is a vertical color band shaped after a broad chisel marker nib. It accompanies details and selected results without becoming a decorative background. Motion is limited to the band's color transition and small state changes, with reduced-motion preferences respected.

## 6. Technical architecture

### 6.1 Project structure

The application uses Compose Multiplatform with shared UI and logic:

```text
ohuhu-converter/
├── composeApp/
│   └── src/
│       ├── commonMain/     shared UI, domain, search, catalog
│       ├── commonTest/     shared tests
│       ├── androidMain/    Android entry point and adapters
│       └── iosMain/        iOS entry point and adapters
├── iosApp/                 thin Xcode host application
├── catalog/
│   ├── generated/          reviewable canonical data and audit
│   ├── overrides/          explicit corrections with reasons
│   └── schema/             catalog schema and validation rules
├── tools/catalog/          deterministic import/generation tooling
└── docs/
```

Shared code is separated into focused packages:

- `catalog`: loading, schema, version, and repository interface;
- `search`: normalization, indexing, ranking, and result grouping;
- `domain`: marker identity, Ohuhu color, and match models;
- `feature.search`: search screen state and UI;
- `feature.detail`: detail state and UI;
- `feature.about`: attribution and limitations;
- `designsystem`: theme, typography, spacing, and reusable components.

Version 1 uses simple state holders and immutable UI state. It does not introduce a dependency-injection or navigation framework unless implementation reveals a concrete need.

### 6.2 Runtime data approach

The generated catalog is a JSON resource packaged with the app. At startup, the app:

1. reads the bundled resource;
2. validates its schema version;
3. parses immutable domain records;
4. builds in-memory code, name, color, and marker-to-set indexes;
5. exposes a read-only catalog repository to shared UI state holders.

The expected data size is small enough that an embedded database would add complexity without practical benefit. A database can be introduced in version 2 if local collection state requires it; the domain repository boundary prevents UI changes.

### 6.3 Domain model

```text
MarkerIdentity
  id: stable string
  system: ohuhu_current | ohuhu_former | copic
  code: string
  name: optional string
  reviewStatus: ReviewStatus
  sourceOnly: boolean

OhuhuColor
  id: stable string
  currentMarkerId: string
  formerMarkerId: string
  hex: string
  rgb: Rgb
  cmyk: Cmyk
  brightness: decimal
  reviewStatus: ReviewStatus

ColorMatch
  id: stable string
  sourceMarkerId: string
  targetMarkerId: string
  quality: unspecified | approximate
  source: SourceLocator(document, optional page, optional row)
  reviewStatus: imported | verified | needs_review
  note: optional string

MarkerSet
  id: stable string
  name: string
  expectedSize: integer

MarkerSetMembership
  markerId: string
  setId: string

CatalogMetadata
  schemaVersion: integer
  catalogVersion: string
  generatedAt: ISO-8601 date-time
  sourceSummaries: list
```

Direction is encoded by `sourceMarkerId` and `targetMarkerId`; no separate boolean or inferred reverse edge exists. Stable IDs are independent of display names so spelling corrections do not break relationships. Every match endpoint is a `MarkerIdentity`. Identities found only in the PDF or set matrix are retained with `sourceOnly = true`, remain searchable, and do not receive fabricated color metadata or a fabricated current/former-code link. Set membership targets current-code identities and remains independent from `OhuhuColor` so source-only set codes can still be represented.

`MarkerSet` and `MarkerSetMembership` are included in version 1 JSON. The displayed count is derived from memberships; the spreadsheet's `Nº Sets` value is an import-time validation input rather than duplicated runtime state.

### 6.4 Catalog generation

The app never reads XLSX or PDF at runtime. A development-time generator:

- imports the source spreadsheet and PDF tables;
- imports the spreadsheet's normalized set map and quality-control sheet;
- normalizes identifiers without discarding original values;
- applies reviewed overrides;
- creates stable IDs and directional edges;
- creates review-needed source-only identities for referenced codes that are absent from the primary lists;
- creates set records and current-marker memberships;
- validates the complete graph;
- emits the runtime JSON and a human-readable audit report.

The generator must be deterministic: identical inputs and overrides produce byte-equivalent catalog content except for optional generation metadata. The catalog version is explicit and visible in the About screen.

## 7. Validation and error handling

Build-time validation fails on:

- duplicate stable IDs;
- duplicate codes within the same system when not explicitly allowlisted;
- malformed HEX, RGB, CMYK, or brightness values;
- disagreement between HEX and RGB;
- match endpoints that cannot be represented as either catalog or source-only identities;
- missing source references;
- unsupported schema versions;
- corrections without a reason;
- duplicate set IDs or duplicate marker/set pairs;
- declared set sizes that disagree with extracted membership counts;
- spreadsheet `Nº Sets` values that disagree with the normalized map.

Warnings are emitted for:

- blank directional matches;
- non-reciprocal match pairs;
- repeated names;
- suspicious spelling differences;
- explicit closest-match records;
- source codes not present in the selected 341-color catalog;
- source-only set codes without color metadata.

Because the runtime catalog is generated and build-validated, load failure should be exceptional. If it occurs, the app shows a stable error screen explaining that the local catalog could not be opened and includes the app/catalog version for a bug report. The app must not crash or silently show an empty catalog.

## 8. Accessibility and platform behavior

- Text and controls meet WCAG AA contrast against fixed theme surfaces.
- The dynamic swatch is never the sole carrier of meaning.
- Touch targets are at least 48 dp where practical.
- Marker codes are exposed as complete accessibility labels rather than character-by-character decoration.
- Large font sizes may reflow metadata instead of clipping it.
- Keyboard focus works on supported external keyboards.
- Reduced-motion preference removes nonessential color transitions.
- Clipboard feedback and back behavior follow each platform's conventions.
- Platform-specific code remains behind small interfaces in shared code.

## 9. Testing strategy

### Catalog tests

- schema and required-field validation;
- stable ID generation;
- uniqueness and referential integrity;
- HEX/RGB/brightness/CMYK consistency;
- correction provenance;
- deterministic generation;
- set-size, membership-count, and source-only set-code coverage;
- expected source coverage and known discrepancy snapshots.

### Shared logic tests

- code normalization and exact ranking;
- name prefix and substring ranking;
- ambiguous cross-system codes;
- directional match lookup;
- multiple matches and approximate labels;
- marker-to-set lookup and derived set count;
- empty and no-result states.

### UI tests

- search landing, grouped results, and details;
- light and dark themes;
- long names and large font scale;
- copy actions and feedback;
- set count and wrapped set-name chips;
- catalog load error state;
- accessibility semantics for key controls.

### Platform checks

- Android and iOS debug builds;
- launch and catalog load on representative phone simulators/emulators;
- navigation/back behavior;
- app icon, display name, version, and About metadata.

## 10. Acceptance criteria

Version 1 is ready when:

1. Android and iOS run the same shared search and detail experience offline.
2. Every imported Ohuhu color record can be found by both current and former code.
3. Copic results expose only source-backed directional references.
4. Ambiguous codes never resolve silently to one system.
5. Explicit approximations and review-needed data are visible.
6. Every cataloged Ohuhu color shows its containing sets and a count derived from validated memberships.
7. The three set-only current codes remain searchable and show their memberships without fabricated color data.
8. Generated catalog validation passes with all intentional warnings documented.
9. A missing or corrupt runtime catalog produces a clear error state rather than a crash.
10. Core search, conversion, set lookup, and catalog tests pass on the shared module.
11. Key screens remain usable with large text and in both themes.
12. The About screen identifies the app as unofficial and explains digital-color and match limitations.

## 11. Deferred version 2 direction

Version 2 may add set filtering/browsing, owned-marker tracking, and set completion. It reuses the version 1 `MarkerSet` and `MarkerSetMembership` records and adds local ownership:

```text
OwnedMarker(ohuhuColorId, localStatus)
```

This extension may introduce local persistence, but it must not require a backend. Set filtering should use the existing marker-to-set index; ownership behavior requires a separate design review before implementation.
