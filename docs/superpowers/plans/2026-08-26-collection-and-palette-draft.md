# Collection and Palette Draft Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an offline marker collection and a persistent 1–8 color palette workspace that accepts locked colors from marker details, while moving Favorites inside Palette.

**Architecture:** Keep Collection, PaletteDraft, and Favorites as separate state domains. Store collection IDs and the palette draft through a shared platform key-value abstraction; connect their state holders at `ReadyApp`. Extract natural marker ordering and OKLab color classification so Sets, Collection, and Palette share one implementation.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, kotlinx.serialization, Android SharedPreferences, iOS NSUserDefaults, kotlin.test.

**Spec:** `docs/superpowers/specs/2026-08-26-collection-and-palette-draft-design.md`

## Global Constraints

- Remain fully offline on Android and iOS.
- Collection, palette draft, and favorites must remain separate persisted concepts.
- Draft accepts 1–8 unique colors; Favorites still require 3–8 colors.
- Manually added colors enter locked; generation preserves locked slots.
- Preserve unrelated catalog changes already present in the worktree.
- Add English and Portuguese copy together.

---

### Task 1: Shared marker ordering and color grouping

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/domain/MarkerOrdering.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/color/ColorClassification.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/sets/MarkerSetBrowserState.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGenerator.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/domain/MarkerOrderingTest.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/color/ColorClassificationTest.kt`

**Interfaces:**
- Produces: `fun compareMarkerCodes(left: String, right: String): Int`
- Produces: `data class ColorMetrics(...)`, `enum class ColorGroup`, `fun OhuhuColor.colorMetrics(): ColorMetrics`, `fun ColorMetrics.colorGroup(): ColorGroup`

- [ ] **Step 1: Write failing ordering and boundary tests**

```kotlin
@Test fun codesSortNaturally() {
    assertEquals(listOf("B2", "B08", "B21", "B111"),
        listOf("B111", "B21", "B08", "B2").sortedWith(Comparator(::compareMarkerCodes)))
}

@Test fun lowChromaIsNeutral() {
    assertEquals(ColorGroup.Neutral, ColorMetrics(0.5, 0.024, 200.0, 0.1).colorGroup())
}
```

- [ ] **Step 2: Run tests and verify missing APIs fail**

Run: `./gradlew :shared:testAndroidHostTest --tests '*MarkerOrderingTest' --tests '*ColorClassificationTest'`

Expected: compilation failure for undefined shared APIs.

- [ ] **Step 3: Implement shared utilities and replace private copies**

```kotlin
enum class ColorGroup { Neutral, RedPink, OrangeYellow, Green, BlueCyan, Purple }

fun ColorMetrics.colorGroup(): ColorGroup = when {
    chroma < 0.025 -> ColorGroup.Neutral
    hue >= 330.0 || hue < 25.0 -> ColorGroup.RedPink
    hue < 100.0 -> ColorGroup.OrangeYellow
    hue < 190.0 -> ColorGroup.Green
    hue < 260.0 -> ColorGroup.BlueCyan
    else -> ColorGroup.Purple
}
```

Move the existing OKLab math unchanged, make Palette use it, and replace the private natural comparator in Sets.

- [ ] **Step 4: Run focused tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*MarkerOrderingTest' --tests '*ColorClassificationTest' --tests '*PaletteGeneratorTest' --tests '*MarkerSetBrowserFactoryTest'`

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain/kotlin shared/src/commonTest/kotlin
git commit -m "refactor: share marker color classification"
```

### Task 2: Persistent Collection domain

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AppLocalStorage.kt`
- Create: `shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidAppLocalStorage.kt`
- Create: `shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosAppLocalStorage.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionModels.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionRepository.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionStateHolder.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionRepositoryTest.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionStateHolderTest.kt`

**Interfaces:**
- Produces: `AppLocalStorage.read(key: String): String?`, `write(key: String, value: String): Boolean`, `rememberAppLocalStorage(): AppLocalStorage`
- Produces: `CollectionStateHolder.toggleMarker(id)`, `toggleSet(markerIds)`, `setState(markerIds): SetOwnership`, `contains(id)`

- [ ] **Step 1: Write failing repository and tri-state tests**

```kotlin
@Test fun partialSetBecomesCompleteThenEmpty() {
    val holder = holderWith("a")
    assertEquals(SetOwnership.Partial, holder.setState(listOf("a", "b")))
    holder.toggleSet(listOf("a", "b"))
    assertEquals(SetOwnership.Complete, holder.setState(listOf("a", "b")))
    holder.toggleSet(listOf("a", "b"))
    assertEquals(SetOwnership.Empty, holder.setState(listOf("a", "b")))
}
```

Cover corrupt JSON fallback and failed writes retaining the new in-memory state while reporting `StorageError`.

- [ ] **Step 2: Run tests and verify failure**

Run: `./gradlew :shared:testAndroidHostTest --tests '*Collection*Test'`

Expected: compilation failure for missing collection types.

- [ ] **Step 3: Implement storage, repository, and holder**

```kotlin
@Serializable data class CollectionEnvelope(
    val schemaVersion: Int = 1,
    val markerIds: Set<String> = emptySet(),
)

enum class SetOwnership { Empty, Partial, Complete }
enum class CollectionMessage { StorageError }
```

Use key `marker_collection_json`, SharedPreferences file `ohuhu_app`, and NSUserDefaults. Apply valid mutations in memory even when the write fails, and expose `CollectionMessage.StorageError` so the session does not lose the user's action.

- [ ] **Step 4: Run focused tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*Collection*Test'`

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain shared/src/androidMain shared/src/iosMain shared/src/commonTest
git commit -m "feat: persist marker collection"
```

### Task 3: Persistent unified Palette workspace

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteDraftRepository.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGenerator.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesStateHolder.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteDraftRepositoryTest.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGeneratorTest.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesStateHolderTest.kt`

**Interfaces:**
- Produces: `PaletteStateHolder.addLocked(markerId): AddToPaletteResult`, `remove(index)`, `clear()`, `updateOwnedMarkerIds(ids)`
- Produces: `PaletteSettings.collectionOnly: Boolean`
- Consumes: `AppLocalStorage`, `PaletteGenerator.resolveEntries(markerIds)`

- [ ] **Step 1: Write failing draft behavior tests**

```kotlin
@Test fun manualColorsAreLockedAndGenerationFillsRemainingSlots() {
    holder.addLocked("ohuhu_current:b05")
    holder.updateSize(3)
    holder.generate()
    assertTrue(holder.state.slots.first().locked)
    assertEquals(3, holder.state.slots.size)
}

@Test fun duplicateAndNinthColorAreRejected() {
    assertEquals(AddToPaletteResult.Added, holder.addLocked(ids.first()))
    assertEquals(AddToPaletteResult.Duplicate, holder.addLocked(ids.first()))
    ids.drop(1).take(7).forEach(holder::addLocked)
    assertEquals(AddToPaletteResult.Full, holder.addLocked(ids[8]))
}
```

Also test filter changes retaining locked slots, target size floor, collection-only candidates, corrupt draft IDs, persistence, and Favorites rejecting fewer than three slots.

- [ ] **Step 2: Run tests and verify failure**

Run: `./gradlew :shared:testAndroidHostTest --tests '*Palette*Test' --tests '*FavoritesStateHolderTest'`

Expected: tests fail against reset-on-filter and non-persistent state.

- [ ] **Step 3: Implement draft envelope and state transitions**

```kotlin
@Serializable data class PaletteDraftEnvelope(
    val schemaVersion: Int = 1,
    val markerIds: List<String> = emptyList(),
    val lockedIndices: Set<Int> = emptySet(),
    val size: Int = 5,
    val style: PaletteStyle = PaletteStyle.All,
    val setId: String? = null,
    val collectionOnly: Boolean = false,
)

enum class AddToPaletteResult { Added, Duplicate, Full, Missing, StorageError }
enum class PaletteMessage { Duplicate, Full, Missing, StorageError, NotEnoughColors }
```

Use key `palette_draft_json`. Persist after every mutation; a failed write keeps the new in-memory draft and emits `PaletteMessage.StorageError`. Filter changes retain locked slots and remove unlocked slots. `generate` receives owned IDs when `collectionOnly` is enabled.

- [ ] **Step 4: Run focused tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*Palette*Test' --tests '*FavoritesStateHolderTest'`

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain shared/src/commonTest
git commit -m "feat: persist palette workspace"
```

### Task 4: Collection, Sets, and marker-detail UI

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/detail/MarkerDetailScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/sets/SetsScreen.kt`
- Modify: `shared/src/commonMain/composeResources/values/strings.xml`
- Modify: `shared/src/commonMain/composeResources/values-pt/strings.xml`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/collection/CollectionSortingTest.kt`

**Interfaces:**
- Consumes: `CollectionStateHolder`, `ColorGroup`, `compareMarkerCodes`, `PaletteStateHolder.addLocked`
- Produces: `enum class CollectionSort { CodeAscending, CodeDescending, ColorGroup }`, `CollectionSorter.sort(entries, order)`

- [ ] **Step 1: Write failing collection sorting tests**

```kotlin
@Test fun colorGroupSortUsesGroupThenHueThenCode() {
    val sorted = sorter.sort(entries, CollectionSort.ColorGroup)
    assertEquals(listOf(ColorGroup.Neutral, ColorGroup.RedPink, ColorGroup.BlueCyan),
        sorted.map { it.group })
}
```

- [ ] **Step 2: Run test and verify failure**

Run: `./gradlew :shared:testAndroidHostTest --tests '*CollectionSortingTest'`

Expected: compilation failure for missing sorter.

- [ ] **Step 3: Implement screens and localized copy**

Collection screen: title, owned count, set ownership controls, sort selector, owned marker list, and empty state. Detail screen: collection toggle plus Add to palette, confirmation, duplicate/full errors, and View palette callback. Sets screen: collection-only toggle and empty-filter message.

```kotlin
MarkerDetailScreen(
    inCollection = collectionHolder.contains(currentId),
    onCollectionToggle = { collectionHolder.toggleMarker(currentId) },
    onAddToPalette = { paletteHolder.addLocked(currentId) },
    onViewPalette = openPalette,
)
```

- [ ] **Step 4: Run collection and existing detail/set tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*Collection*Test' --tests '*MarkerDetailStateTest' --tests '*MarkerSetBrowserFactoryTest'`

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain shared/src/commonTest
git commit -m "feat: add collection and detail actions"
```

### Task 5: Palette/Favorites consolidation and root navigation

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesScreen.kt`
- Modify: `shared/src/commonMain/composeResources/values/strings.xml`
- Modify: `shared/src/commonMain/composeResources/values-pt/strings.xml`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/navigation/AppNavigatorTest.kt`

**Interfaces:**
- Consumes: all holders from Tasks 2–4.
- Produces: root tabs `Converter`, `Sets`, `Palette`, `Collection`; Palette sections `Create`, `Favorites`.

- [ ] **Step 1: Update navigation tests to expect four root tabs and Palette section restoration**

```kotlin
@Test fun favoriteDetailReturnsToPaletteFavorites() {
    navigator.openFavoriteDetail("favorite-1")
    navigator.goBack()
    assertEquals(Destination.Search, navigator.current)
}
```

Keep root-section state in `ReadyApp` saveable state; no new navigation destination is required for the Palette subsections.

- [ ] **Step 2: Run navigation tests before implementation**

Run: `./gradlew :shared:testAndroidHostTest --tests '*AppNavigatorTest'`

Expected: new integration expectations fail until root composition changes.

- [ ] **Step 3: Wire holders, bottom navigation, and internal Palette selector**

```kotlin
private enum class RootTab { Converter, Sets, Palette, Collection }
private enum class PaletteSection { Create, Favorites }
```

Create `AppLocalStorage`, Collection repository/holder, and PaletteDraft repository/holder once in `ReadyApp`. Route View palette to `RootTab.Palette` + `PaletteSection.Create`; opening Favorites uses the internal section. Keep favorite detail behavior unchanged.

- [ ] **Step 4: Run all shared tests**

Run: `./gradlew :shared:allTests`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add shared/src
git commit -m "feat: integrate collection palette workspace"
```

### Task 6: Full verification and documentation

**Files:**
- Modify only if behavior changed: `README.md`, `ROADMAP.md`

**Interfaces:**
- Consumes: completed feature.
- Produces: verified Android/iOS shared behavior and Android debug artifact.

- [ ] **Step 1: Scan diffs and ensure catalog edits are preserved but not accidentally mixed into feature commits**

Run: `git status --short && git diff --check && git diff --stat`

Expected: no whitespace errors; only intended feature files plus the pre-existing catalog/output changes.

- [ ] **Step 2: Run catalog tests because the worktree contains catalog changes**

Run: `python3 -m unittest discover -s tools/catalog/tests -v`

Expected: 16 tests pass.

- [ ] **Step 3: Run multiplatform tests and Android build**

Run: `./gradlew :shared:allTests :androidApp:assembleDebug`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Manually verify primary flows**

Verify: set empty/partial/complete; detail collection toggle; Add/View palette; duplicate/eight-color errors; Generate preserves locked items; draft survives restart; Favorites is inside Palette; all three Collection sorts; English and Portuguese copy.

- [ ] **Step 5: Commit any final documentation-only changes**

```bash
git add README.md ROADMAP.md
git commit -m "docs: document collection workflow"
```

Skip this commit when neither file changed.
