# Ohuhu Converter Compose App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the polished, fully offline Android and iOS Ohuhu Converter app that loads the validated catalog, searches all three code systems, and presents directional marker references accurately.

**Architecture:** One Compose Multiplatform application shares domain models, JSON loading, search, state holders, navigation state, design system, and screens in `commonMain`. Android and iOS remain thin hosts with small platform adapters for clipboard/version details; the bundled catalog is copied from the catalog pipeline output during the build.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Material 3, Compose Resources, kotlinx.serialization JSON, Kotlin Test, Android SDK 26+, Xcode 26.5+.

**Spec:** `docs/superpowers/specs/2026-08-23-ohuhu-converter-design.md`

## Global Constraints

- Complete `docs/superpowers/plans/2026-08-23-catalog-pipeline.md` first; `catalog/generated/catalog.json` is this plan's source of truth.
- Target only Android and iOS; do not enable desktop, web, or Wasm targets.
- Use package/application ID `com.jesstoselli.ohuhuconverter` for the initial local build.
- Android minimum SDK is 26.
- Use the stable dependency versions emitted by the official Kotlin Multiplatform wizard at scaffold time; record them in `gradle/libs.versions.toml` and do not use alpha dependencies.
- The app must request no network permission and perform no HTTP calls.
- No database, dependency-injection framework, navigation framework, analytics SDK, or image-loading library in version 1.
- Preserve source mapping direction and never infer reverse matches.
- Do not fabricate a Copic color swatch or color metadata.
- Display set membership on details, but do not add set filtering/browsing in version 1.
- Keep marker-to-set indexes reusable by a future set filter without changing the JSON contract.
- Fixed beige/espresso themes replace Android dynamic color for cross-platform identity.
- UI strings are Portuguese in version 1 and live in Compose string resources.
- Large text, screen readers, 48 dp touch targets, reduced motion, and deterministic no-result/error states are required.

---

## File map

```text
settings.gradle.kts                                  generated root settings
build.gradle.kts                                     generated root plugins
gradle/libs.versions.toml                            stable dependency versions
composeApp/build.gradle.kts                          Android/iOS targets and catalog copy
composeApp/src/commonMain/composeResources/files/catalog.json
composeApp/src/commonMain/composeResources/font/     bundled product fonts
composeApp/src/commonMain/composeResources/values/strings.xml
composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt
composeApp/src/commonMain/kotlin/.../domain/          serializable catalog models
composeApp/src/commonMain/kotlin/.../catalog/         decoder/repository/load state
composeApp/src/commonMain/kotlin/.../search/          normalization/index/ranking
composeApp/src/commonMain/kotlin/.../designsystem/    theme, type, spacing, components
composeApp/src/commonMain/kotlin/.../feature/search/  search state and screen
composeApp/src/commonMain/kotlin/.../feature/detail/  details and match sections
composeApp/src/commonMain/kotlin/.../feature/about/   attribution/limitations
composeApp/src/commonMain/kotlin/.../platform/        shared platform interfaces
composeApp/src/androidMain/                           Android host/adapters
composeApp/src/iosMain/                               iOS host/adapters
composeApp/src/commonTest/                            shared logic/state tests
iosApp/                                               thin generated Xcode host
README.md                                             local build and data workflow
```

### Task 1: Official Android/iOS scaffold and offline catalog resource

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle/libs.versions.toml`
- Create: `gradlew`
- Create: `gradlew.bat`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `composeApp/build.gradle.kts`
- Create: generated Android/iOS host files under `composeApp/src/androidMain`, `composeApp/src/iosMain`, and `iosApp`
- Create: `composeApp/src/commonMain/composeResources/values/strings.xml`

**Interfaces:**
- Consumes: `catalog/generated/catalog.json` from the completed catalog plan.
- Produces: buildable Android/iOS shell, Compose Resources setup, serialization dependency, and Gradle task `syncCatalog`.

- [ ] **Step 1: Generate the official shared-UI scaffold**

Use the official Kotlin Multiplatform wizard at `https://kmp.jetbrains.com` with these exact selections:

```text
Project name: OhuhuConverter
Project ID: com.jesstoselli.ohuhuconverter
Platforms: Android, iOS
UI: Share UI with Compose Multiplatform
Android minimum SDK: 26
Tests: enabled
```

Copy the generated project into this repository without overwriting `docs/` or `catalog/`. Remove any generated desktop/web targets. Keep the wizard's stable Kotlin, Compose, Android Gradle Plugin, and Gradle wrapper versions.

- [ ] **Step 2: Verify the untouched scaffold**

Run:

```bash
./gradlew :composeApp:allTests :composeApp:assembleDebug
```

Expected: Gradle succeeds before product code is introduced.

- [ ] **Step 3: Add serialization and catalog resource synchronization**

In `composeApp/build.gradle.kts`, apply the Kotlin serialization plugin using the same Kotlin version as the scaffold. Add `kotlinx-serialization-json` to `commonMain` and Kotlin test dependencies to `commonTest`.

Add:

```kotlin
val syncCatalog by tasks.registering(Copy::class) {
    from(rootProject.layout.projectDirectory.file("catalog/generated/catalog.json"))
    into(layout.projectDirectory.dir("src/commonMain/composeResources/files"))
}

tasks.matching { task ->
    task.name.contains("prepareComposeResources", ignoreCase = true) ||
        task.name.contains("generateResourceAccessors", ignoreCase = true)
}.configureEach {
    dependsOn(syncCatalog)
}
```

Fail `syncCatalog` with a readable Gradle error if the generated catalog is absent; do not fall back to an empty file.

- [ ] **Step 4: Add the initial Portuguese resources**

```xml
<!-- composeApp/src/commonMain/composeResources/values/strings.xml -->
<resources>
    <string name="app_name">Ohuhu Converter</string>
    <string name="search_hint">Digite um código ou nome</string>
    <string name="search_examples">Experimente B05, B050 ou Robin's Egg Blue</string>
    <string name="no_results_title">Nenhuma cor encontrada</string>
    <string name="no_results_body">Confira o código ou tente uma parte do nome da cor.</string>
    <string name="catalog_error_title">Não foi possível abrir o catálogo</string>
    <string name="catalog_error_body">Reinstale ou atualize o app. Informe as versões do app e do catálogo ao relatar o problema.</string>
    <string name="unofficial_notice">Projeto comunitário não oficial, sem vínculo com Ohuhu ou Copic.</string>
</resources>
```

- [ ] **Step 5: Verify resource generation and offline manifest**

Run:

```bash
./gradlew :composeApp:syncCatalog :composeApp:generateComposeResClass :composeApp:assembleDebug
rg -n "INTERNET|android.permission.INTERNET" composeApp/src || true
```

Expected: catalog copied, resource accessors generated, Android builds, and no internet permission exists.

- [ ] **Step 6: Commit the scaffold**

```bash
git add settings.gradle.kts build.gradle.kts gradle gradlew gradlew.bat composeApp iosApp
git commit -m "feat: scaffold Android and iOS app"
```

### Task 2: Runtime catalog decoder and repository

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/domain/CatalogModels.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/catalog/CatalogDecoder.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/catalog/CatalogRepository.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/catalog/BundledCatalogRepository.kt`
- Create: `composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/TestCatalogFixtures.kt`
- Create: `composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/catalog/CatalogDecoderTest.kt`

**Interfaces:**
- Consumes: schema version 1 JSON from `Res.readBytes("files/catalog.json")`.
- Produces: serializable models, `CatalogDecoder.decode(String): Catalog`, `CatalogRepository.load(): Result<Catalog>`, `BundledCatalogRepository`, and shared test fixtures `validCatalogJson`, `searchFixtureCatalog()`, and `directionalFixtureCatalog()`.

- [ ] **Step 1: Write decoder tests for valid data and unsupported schema**

```kotlin
class CatalogDecoderTest {
    private val decoder = CatalogDecoder()

    @Test
    fun decodesMarkerSystemsAndDirectionalMatch() {
        val catalog = decoder.decode(validCatalogJson)

        assertEquals(1, catalog.metadata.schemaVersion)
        assertEquals(MarkerSystem.Copic, catalog.markers.first().system)
        assertEquals("copic:b00", catalog.matches.single().sourceMarkerId)
        assertEquals("ohuhu_former:b030", catalog.matches.single().targetMarkerId)
        assertEquals(2, catalog.markerSets.size)
        assertEquals(2, catalog.setMemberships.size)
    }

    @Test
    fun rejectsUnsupportedSchemaVersion() {
        val error = assertFailsWith<UnsupportedCatalogSchema> {
            decoder.decode(validCatalogJson.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"))
        }
        assertEquals(2, error.actualVersion)
    }
}
```

- [ ] **Step 2: Run the test and verify missing types**

Run: `./gradlew :composeApp:allTests`  
Expected: Kotlin compilation fails because catalog types do not exist.

- [ ] **Step 3: Implement serialization models matching the JSON contract**

```kotlin
@Serializable
data class Catalog(
    val metadata: CatalogMetadata,
    val markers: List<MarkerIdentity>,
    val ohuhuColors: List<OhuhuColor>,
    val matches: List<ColorMatch>,
    val markerSets: List<MarkerSet>,
    val setMemberships: List<MarkerSetMembership>,
)

@Serializable
enum class MarkerSystem {
    @SerialName("ohuhu_current") OhuhuCurrent,
    @SerialName("ohuhu_former") OhuhuFormer,
    @SerialName("copic") Copic,
}

@Serializable
data class MarkerIdentity(
    val id: String,
    val system: MarkerSystem,
    val code: String,
    val name: String? = null,
    val reviewStatus: ReviewStatus,
    val sourceOnly: Boolean,
)
```

Define `CatalogMetadata`, `Rgb`, `Cmyk`, `OhuhuColor`, `ColorMatch`, `MarkerSet`, `MarkerSetMembership`, `ReviewStatus`, `MatchQuality`, and `SourceLocator` with property names identical to the schema.

Create `TestCatalogFixtures.kt` with one valid schema-version-1 JSON string and builders for: three marker systems sharing code `120`; an Ohuhu color linking current `B03` to former `B030`; Copic `B00`; the single directed edge `copic:b00 -> ohuhu_former:b030`; sets `48 Pastel Sweetness` and `320 Colors`; and two memberships for `ohuhu_current:b03`. Every later common test imports these fixtures rather than redefining the graph.

- [ ] **Step 4: Implement strict decoding and the bundled repository**

```kotlin
class CatalogDecoder {
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    fun decode(text: String): Catalog {
        val catalog = json.decodeFromString<Catalog>(text)
        if (catalog.metadata.schemaVersion != 1) {
            throw UnsupportedCatalogSchema(catalog.metadata.schemaVersion)
        }
        return catalog
    }
}

interface CatalogRepository {
    suspend fun load(): Result<Catalog>
}

class BundledCatalogRepository(
    private val decoder: CatalogDecoder = CatalogDecoder(),
) : CatalogRepository {
    override suspend fun load(): Result<Catalog> = runCatching {
        val bytes = Res.readBytes("files/catalog.json")
        decoder.decode(bytes.decodeToString())
    }
}
```

- [ ] **Step 5: Verify decoding and commit**

Run: `./gradlew :composeApp:allTests`  
Expected: both tests pass.

```bash
git add composeApp/src/commonMain composeApp/src/commonTest
git commit -m "feat: load bundled marker catalog"
```

### Task 3: Deterministic universal search

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/search/SearchModels.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/search/SearchNormalizer.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/search/SearchIndex.kt`
- Create: `composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/search/SearchIndexTest.kt`

**Interfaces:**
- Consumes: `Catalog` and `MarkerIdentity`.
- Produces: `SearchIndex(catalog)`, `search(query: String): SearchResponse`, `SearchResponse`, `SearchGroup`, and `SearchHit`.

- [ ] **Step 1: Write ranking and ambiguity tests**

```kotlin
class SearchIndexTest {
    private val index = SearchIndex(searchFixtureCatalog())

    @Test
    fun exactCodeRanksBeforeNameMatches() {
        val response = index.search("B05")
        assertEquals("B05", response.groups.first().hits.first().marker.code)
        assertEquals(MatchKind.ExactCode, response.groups.first().hits.first().matchKind)
    }

    @Test
    fun sameCodeIsGroupedBySystemInsteadOfGuessed() {
        val response = index.search("120")
        assertEquals(
            listOf(MarkerSystem.OhuhuCurrent, MarkerSystem.OhuhuFormer, MarkerSystem.Copic),
            response.groups.map(SearchGroup::system),
        )
    }

    @Test
    fun namePrefixRanksBeforeSubstring() {
        val response = index.search("blue")
        val kinds = response.groups.flatMap { it.hits }.map { it.matchKind }
        assertTrue(kinds.indexOf(MatchKind.NamePrefix) < kinds.lastIndexOf(MatchKind.NameSubstring))
    }

    @Test
    fun blankQueryReturnsEmptyLandingState() {
        assertEquals(SearchQueryState.Empty, index.search("   ").state)
    }
}
```

- [ ] **Step 2: Run tests and verify missing search implementation**

Run: `./gradlew :composeApp:allTests`  
Expected: Kotlin compilation fails on missing search types.

- [ ] **Step 3: Implement normalization, ranking, and stable grouping**

```kotlin
internal fun normalizeCode(value: String): String = value.trim().uppercase()

internal fun normalizeName(value: String): String = value
    .trim()
    .lowercase()
    .replace(Regex("\\s+"), " ")

enum class MatchKind(val rank: Int) {
    ExactCode(0),
    NamePrefix(1),
    NameSubstring(2),
}

enum class SearchQueryState { Empty, Results, NoResults }

data class SearchResponse(
    val query: String,
    val state: SearchQueryState,
    val groups: List<SearchGroup>,
)
```

Index exact normalized codes and normalized names once in the constructor. Search all systems, then sort by `matchKind.rank`, system order `OhuhuCurrent`, `OhuhuFormer`, `Copic`, normalized code, and stable marker ID. Do not use edit distance or infer a preferred brand.

- [ ] **Step 4: Verify and commit search**

Run: `./gradlew :composeApp:allTests`  
Expected: all four tests pass.

```bash
git add composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/search composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/search
git commit -m "feat: add universal marker search"
```

### Task 4: Beige/espresso design system and marker signature

**Files:**
- Create: `composeApp/src/commonMain/composeResources/font/bricolage_grotesque.ttf`
- Create: `composeApp/src/commonMain/composeResources/font/source_sans_3.ttf`
- Create: `composeApp/src/commonMain/composeResources/font/jetbrains_mono.ttf`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/designsystem/ColorTokens.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/designsystem/Type.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/designsystem/Theme.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/designsystem/ChiselColorBand.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/designsystem/MarkerCode.kt`

**Interfaces:**
- Consumes: Compose Resources font accessors and a marker HEX string.
- Produces: `OhuhuConverterTheme`, `ChiselColorBand(hex, modifier)`, and `MarkerCode(text, modifier)`.

- [ ] **Step 1: Add the three OFL font assets from the official Google Fonts repository**

Use the static or variable TTF files for Bricolage Grotesque, Source Sans 3, and JetBrains Mono from `https://github.com/google/fonts`. Keep their OFL license text under `composeApp/src/commonMain/composeResources/font/OFL.txt` if one common license file covers the downloaded versions; otherwise retain each supplied license file.

- [ ] **Step 2: Implement fixed light/dark tokens**

```kotlin
internal val LightPaper = Color(0xFFE8E0D2)
internal val LightSurface = Color(0xFFF7F3EB)
internal val LightInk = Color(0xFF292622)
internal val LightMuted = Color(0xFF756B60)
internal val LightRule = Color(0xFFC9BDAA)

internal val DarkEspresso = Color(0xFF1E1B18)
internal val DarkSurface = Color(0xFF29251F)
internal val DarkInk = Color(0xFFF3EBDD)
internal val DarkMuted = Color(0xFFB6AA99)
internal val DarkRule = Color(0xFF4B4339)
```

Build Material 3 schemes from these values. Do not call `dynamicLightColorScheme` or `dynamicDarkColorScheme`.

- [ ] **Step 3: Implement typography and the chisel-band signature**

Use Bricolage Grotesque for title roles, Source Sans 3 for body/labels, and JetBrains Mono for codes/values. `ChiselColorBand` parses a validated catalog HEX, draws a vertical rounded band with one diagonally clipped end, and adds a visible outline when the marker color has insufficient contrast with the surface. It must expose `contentDescription = null`; surrounding text carries meaning.

- [ ] **Step 4: Add focused common preview/sample content**

Create a `DesignSystemSample` composable in the same package displaying `B05`, `B050`, `Robin's Egg Blue`, both themes, the search field, a quality badge, and a chisel band using `#67E4F3`. Keep it out of release navigation.

- [ ] **Step 5: Compile resources and commit**

Run:

```bash
./gradlew :composeApp:generateComposeResClass :composeApp:allTests :composeApp:assembleDebug
```

Expected: fonts generate accessors and Android compilation succeeds.

```bash
git add composeApp/src/commonMain/composeResources composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/designsystem
git commit -m "feat: add marker-inspired design system"
```

### Task 5: Search feature state and screen

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchUiState.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchStateHolder.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchResultCard.kt`
- Create: `composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchStateHolderTest.kt`

**Interfaces:**
- Consumes: `SearchIndex`, `SearchResponse`, design-system components, and `onMarkerSelected(markerId: String)`.
- Produces: `SearchStateHolder`, immutable `SearchUiState`, and `SearchScreen(state, onQueryChanged, onMarkerSelected, onAbout)`.

- [ ] **Step 1: Write state-holder transition tests**

```kotlin
class SearchStateHolderTest {
    @Test
    fun startsWithExamplesThenShowsGroupedResults() {
        val holder = SearchStateHolder(SearchIndex(searchFixtureCatalog()))
        assertIs<SearchContent.Landing>(holder.state.value.content)

        holder.updateQuery("120")

        val results = assertIs<SearchContent.Results>(holder.state.value.content)
        assertEquals(3, results.groups.size)
    }

    @Test
    fun unmatchedQueryShowsActionableEmptyState() {
        val holder = SearchStateHolder(SearchIndex(searchFixtureCatalog()))
        holder.updateQuery("not-a-marker")
        assertIs<SearchContent.NoResults>(holder.state.value.content)
    }
}
```

- [ ] **Step 2: Run tests and verify missing feature types**

Run: `./gradlew :composeApp:allTests`  
Expected: Kotlin compilation fails on missing search feature types.

- [ ] **Step 3: Implement synchronous local state transitions**

`SearchStateHolder` owns a `MutableStateFlow<SearchUiState>`. `updateQuery()` searches immediately because the in-memory catalog is small; do not add artificial debounce or coroutines. Preserve query and results while details are open.

- [ ] **Step 4: Implement the search screen**

Build:

- top wordmark and About action;
- one search field with clear button and Portuguese hint;
- landing examples;
- grouped headings `Ohuhu - código atual`, `Ohuhu - código antigo`, and `Copic`;
- result cards with monospaced code, name, optional chisel swatch, and source-only/review badge;
- explicit no-result content.

Cards use minimum 48 dp touch height and full semantic labels such as `"B050, código antigo Ohuhu, Robin's Egg Blue"`.

- [ ] **Step 5: Verify and commit search UI**

Run: `./gradlew :composeApp:allTests :composeApp:assembleDebug`  
Expected: tests and Android build pass.

```bash
git add composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/search
git commit -m "feat: build grouped marker search screen"
```

### Task 6: Details, About, navigation, and platform clipboard

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/detail/MarkerDetailState.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/detail/MarkerDetailScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/detail/DirectionalMatches.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/about/AboutScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/ClipboardWriter.kt`
- Create: `composeApp/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidClipboardWriter.kt`
- Create: `composeApp/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosClipboardWriter.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Create: `composeApp/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/detail/MarkerDetailStateTest.kt`

**Interfaces:**
- Consumes: catalog IDs, directional edges, design system, and catalog metadata.
- Produces: `MarkerDetailStateFactory.create(markerId)`, `ClipboardWriter.write(label, value)`, and top-level `App()`.

- [ ] **Step 1: Write directional detail tests**

```kotlin
class MarkerDetailStateTest {
    @Test
    fun doesNotDisplayUnstoredReverseEdge() {
        val state = MarkerDetailStateFactory(directionalFixtureCatalog()).create("ohuhu_former:b030")
        assertTrue(state.outgoingMatches.isEmpty())
        assertEquals(listOf("copic:b00"), state.incomingMatches.map { it.marker.id })
    }

    @Test
    fun copicDetailHasNoFabricatedSwatch() {
        val state = MarkerDetailStateFactory(directionalFixtureCatalog()).create("copic:b00")
        assertNull(state.colorMetadata)
    }

    @Test
    fun linkedOhuhuIdentityShowsBothCodes() {
        val state = MarkerDetailStateFactory(directionalFixtureCatalog()).create("ohuhu_former:b030")
        assertEquals("B03", state.currentIdentity?.code)
        assertEquals("B030", state.formerIdentity?.code)
    }

    @Test
    fun derivesSetCountAndNamesFromCurrentMarkerMemberships() {
        val state = MarkerDetailStateFactory(directionalFixtureCatalog()).create("ohuhu_former:b030")
        assertEquals(2, state.markerSets.size)
        assertEquals(listOf("48 Pastel Sweetness", "320 Colors"), state.markerSets.map { it.name })
    }
}
```

- [ ] **Step 2: Run tests and verify missing detail types**

Run: `./gradlew :composeApp:allTests`  
Expected: Kotlin compilation fails on missing detail types.

- [ ] **Step 3: Implement detail state from explicit graph direction**

Build marker/color/set maps once. `outgoingMatches` contains edges whose `sourceMarkerId` equals the selected ID; `incomingMatches` contains edges whose `targetMarkerId` equals it. Link current/former Ohuhu identities only through `OhuhuColor`. Resolve set membership through the linked current-code identity, or directly for a source-only current identity. Sort sets by the catalog's stable set order and derive the displayed count from the resulting list. Surface `approximate`, `needs_review`, and `sourceOnly` independently.

- [ ] **Step 4: Implement detail and About screens**

The Ohuhu detail shows chisel band, current/former names and codes, HEX/RGB/CMYK/brightness, copy actions, outgoing references, and incoming references under distinct Portuguese headings. It also shows `Disponível em N sets` followed by wrapping set-name chips. The Copic/source-only detail omits unavailable metadata instead of rendering blank fields; a set-only Ohuhu identity still shows its memberships.

The About screen includes app name, app version, catalog version/date, unofficial notice, digital-color limitation, non-exact-match limitation, and human-readable source titles without embedding local filesystem paths.

- [ ] **Step 5: Implement platform clipboard adapters**

```kotlin
interface ClipboardWriter {
    fun write(label: String, value: String)
}
```

Android uses `android.content.ClipboardManager` and `ClipData.newPlainText`. iOS uses `UIPasteboard.generalPasteboard.string`. Inject the adapter at the platform entry point and show shared snackbar confirmation `"Copiado"` after successful writes.

- [ ] **Step 6: Implement framework-free navigation**

```kotlin
sealed interface AppRoute {
    data object Search : AppRoute
    data class Detail(val markerId: String) : AppRoute
    data object About : AppRoute
}
```

`App()` owns the current route and one `SearchStateHolder`. Back from Detail/About returns to Search without losing the query. Android system back and iOS navigation back invoke the same route transition.

- [ ] **Step 7: Verify and commit details/navigation**

Run: `./gradlew :composeApp:allTests :composeApp:assembleDebug`  
Expected: all common tests and Android build pass.

```bash
git add composeApp/src/commonMain composeApp/src/androidMain composeApp/src/iosMain composeApp/src/commonTest
git commit -m "feat: add directional details and about screen"
```

### Task 7: Load/error states, accessibility pass, and platform verification

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/catalog/CatalogLoadState.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/catalog/CatalogLoader.kt`
- Create: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/error/CatalogErrorScreen.kt`
- Modify: `composeApp/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Create: Android adaptive icon assets under `composeApp/src/androidMain/res/mipmap-anydpi-v26/` and `drawable/`
- Create: iOS app icon set under `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`
- Modify: Android manifest/app label and iOS Info.plist display metadata
- Create: `README.md`

**Interfaces:**
- Consumes: `CatalogRepository` and all completed screens.
- Produces: `CatalogLoadState.Loading`, `.Ready`, `.Error`; production app wiring; documented local workflow.

- [ ] **Step 1: Implement explicit startup states**

```kotlin
sealed interface CatalogLoadState {
    data object Loading : CatalogLoadState
    data class Ready(val catalog: Catalog) : CatalogLoadState
    data class Error(val appVersion: String, val catalogVersion: String?) : CatalogLoadState
}
```

Load once in a lifecycle-aware shared coroutine. The loading state uses a quiet progress indicator. Error renders the exact Portuguese resource copy and versions; it never navigates to an empty search index.

- [ ] **Step 2: Perform the accessibility implementation pass**

Verify and adjust:

- minimum 48 dp interactive targets;
- no clipped code/name at font scale 2.0;
- semantics that read full codes naturally;
- every icon-only action has a Portuguese description;
- decorative chisel bands are hidden from accessibility;
- swatch color is always accompanied by text values;
- light/dark fixed-text contrast reaches WCAG AA;
- motion reads `LocalMotionDurationScale.current.scaleFactor`; when the factor is `0f`, chisel-band and state transitions update immediately.

- [ ] **Step 3: Add the cross-platform app icon and metadata without network permission**

Create one simple icon: a charcoal rounded square, warm-paper inset, and a diagonal broad-nib band using taupe rather than a specific marker color. Export the required Android adaptive foreground/background resources and every size in the iOS `AppIcon` asset set. Set Android/iOS display name to `Ohuhu Converter`, initial version to `1.0.0`, and catalog version from runtime metadata. Confirm neither platform configuration declares networking entitlements/permissions.

- [ ] **Step 4: Document the reproducible workflow**

`README.md` must include:

```text
Prerequisites: JDK 21, Android Studio with Android SDK 26+, Xcode 26.5+, Python 3.9+
1. Run the catalog pipeline using the two local source paths.
2. Run ./gradlew :composeApp:syncCatalog.
3. Run Android from the composeApp configuration.
4. Open iosApp in Xcode and run an iPhone simulator.
5. Run shared tests and both platform build checks.
```

Also document that the project is unofficial, works offline, and excludes raw source documents pending redistribution review.

- [ ] **Step 5: Run shared and Android verification**

```bash
./gradlew clean :composeApp:allTests :composeApp:assembleDebug
rg -n "INTERNET|android.permission.INTERNET|http://|https://" composeApp/src || true
```

Expected: all tests/builds pass; the URL scan finds only attribution/license text if any, never runtime endpoints or Android internet permission.

- [ ] **Step 6: Build the iOS simulator app**

```bash
xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -sdk iphonesimulator \
  -configuration Debug \
  CODE_SIGNING_ALLOWED=NO \
  build
```

Expected: `** BUILD SUCCEEDED **`.

- [ ] **Step 7: Perform visual checks on both platforms**

On one Android phone emulator and one iPhone simulator, capture and inspect:

1. landing search in light theme;
2. ambiguous `120` grouped results;
3. `B050` Ohuhu detail with chisel band;
4. set section wrapping nine membership chips without clipping;
5. source-only `E111` detail showing sets without fabricated color data;
6. Copic detail without fabricated swatch;
7. approximate/review badge;
8. no-result state;
9. About screen;
10. dark theme;
11. large text at 200%;
12. forced catalog-load error using a debug-only fake repository.

Fix clipping, contrast, touch-target, navigation, or hierarchy defects before continuing. Do not retain debug error injection in release wiring.

- [ ] **Step 8: Commit the verified MVP**

```bash
git add composeApp iosApp README.md
git commit -m "feat: complete offline marker converter MVP"
```

## App completion check

```bash
python3 -m unittest discover -s tools/catalog/tests -v
./gradlew clean :composeApp:allTests :composeApp:assembleDebug
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
git diff --check
git status --short
```

Expected: catalog tests, shared tests, Android build, and iOS build pass; diff check and worktree are clean; the visual checklist has no unresolved severe defect.
