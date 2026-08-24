# Favorite Palettes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add fully offline saving, listing, viewing, reusing, and deleting of complete marker palettes on Android and iOS.

**Architecture:** A common repository serializes a small versioned JSON envelope behind a platform key-value interface. Compose state holders coordinate persistence and restoration, while Android `SharedPreferences` and iOS `NSUserDefaults` provide actual storage. Favorites becomes a third root tab and favorite details use the existing child-destination navigation pattern.

**Tech Stack:** Kotlin 2.4.10, Kotlin Multiplatform, Compose Multiplatform Material 3, kotlinx.serialization JSON, Android SharedPreferences, iOS NSUserDefaults, kotlin.test.

**Spec:** `docs/superpowers/specs/2026-08-24-favorite-palettes-design.md`

## Global Constraints

- Save complete palettes only; never save individual markers.
- Keep all persistence offline and add no storage dependency.
- Reject duplicate marker sets regardless of order or name.
- Restore size, style, set, ordered colors, and lock every restored color.
- Provide all new copy in English and Portuguese.
- Invalid or unsupported persisted data must not prevent app startup.

---

### Task 1: Versioned favorite repository

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritePaletteModels.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritePaletteRepository.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/FavoritePaletteStorage.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritePaletteRepositoryTest.kt`

**Interfaces:**
- Produces: `FavoritePaletteStorage.read(): String?`, `FavoritePaletteStorage.write(value: String): Boolean`.
- Produces: `FavoritePalette(id, customName, automaticIndex, markerIds, size, style, setId, createdAtEpochMillis)`.
- Produces: `FavoritePaletteRepository.favorites`, `save(draft)`, and `remove(id)`.

- [ ] **Step 1: Write repository tests**

Cover JSON round-trip, newest-first order, blank-name automatic indexing, same-color duplicate detection independent of order, repeated custom names, removal, invalid JSON, unsupported schema version, and failed writes. Use an in-memory storage and injected clock:

```kotlin
private class MemoryStorage(var value: String? = null, var canWrite: Boolean = true) : FavoritePaletteStorage {
    override fun read(): String? = value
    override fun write(value: String): Boolean {
        if (!canWrite) return false
        this.value = value
        return true
    }
}

@Test
fun duplicateMarkerSetIsRejectedRegardlessOfOrder() {
    val repository = FavoritePaletteRepository(MemoryStorage(), now = { 100L })
    assertIs<SaveFavoriteResult.Saved>(repository.save(draft("", listOf("a", "b"))))
    assertEquals(SaveFavoriteResult.Duplicate, repository.save(draft("Other", listOf("b", "a"))))
}
```

- [ ] **Step 2: Run the focused test and confirm failure**

Run: `./gradlew :shared:testAndroidHostTest --tests '*FavoritePaletteRepositoryTest*'`

Expected: compilation fails because favorite repository types do not exist.

- [ ] **Step 3: Implement serializable models and repository**

Use these contracts:

```kotlin
@Serializable
data class FavoritePalette(
    val id: String,
    val customName: String? = null,
    val automaticIndex: Int,
    val markerIds: List<String>,
    val size: Int,
    val style: PaletteStyle,
    val setId: String? = null,
    val createdAtEpochMillis: Long,
)

data class FavoritePaletteDraft(
    val customName: String?,
    val markerIds: List<String>,
    val settings: PaletteSettings,
)

sealed interface SaveFavoriteResult {
    data class Saved(val favorite: FavoritePalette) : SaveFavoriteResult
    data object Duplicate : SaveFavoriteResult
    data object StorageError : SaveFavoriteResult
}

interface FavoritePaletteStorage {
    fun read(): String?
    fun write(value: String): Boolean
}
```

Persist `FavoritePaletteEnvelope(schemaVersion = 1, nextSequence, favorites)`. Build IDs as `favorite-<nextSequence>-<createdAtEpochMillis>`. For blank names, set `automaticIndex` to one more than the greatest automatic index already stored; custom names use `automaticIndex = 0`. Compare duplicates with `markerIds.toSet()` plus equal set size. Only replace in-memory favorites after a successful write. Catch decode/read exceptions and expose an empty list.

- [ ] **Step 4: Run repository tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*FavoritePaletteRepositoryTest*'`

Expected: all repository tests pass.

- [ ] **Step 5: Commit repository core**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/FavoritePaletteStorage.kt shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites
git commit -m "feat: add favorite palette repository"
```

### Task 2: Android and iOS storage adapters

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/FavoritePaletteStorage.kt`
- Create: `shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidFavoritePaletteStorage.kt`
- Create: `shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosFavoritePaletteStorage.kt`

**Interfaces:**
- Consumes: `FavoritePaletteStorage` from Task 1.
- Produces: `@Composable expect fun rememberFavoritePaletteStorage(): FavoritePaletteStorage`.
- Produces: `expect fun currentEpochMillis(): Long`.

- [ ] **Step 1: Declare common platform factories**

Add:

```kotlin
@Composable
expect fun rememberFavoritePaletteStorage(): FavoritePaletteStorage

expect fun currentEpochMillis(): Long
```

- [ ] **Step 2: Compile to confirm missing actual implementations**

Run: `./gradlew :shared:compileAndroidMain :shared:compileKotlinIosSimulatorArm64`

Expected: compilation fails with missing Android and iOS actual declarations.

- [ ] **Step 3: Implement Android storage**

Use `LocalContext.current`, `remember(context)`, a private preference file named `ohuhu_favorites`, key `favorite_palettes_json`, and synchronous `commit()` so failure is observable. Implement `actual fun currentEpochMillis()` with `System.currentTimeMillis()`.

```kotlin
@Composable
actual fun rememberFavoritePaletteStorage(): FavoritePaletteStorage {
    val context = LocalContext.current
    return remember(context) { AndroidFavoritePaletteStorage(context) }
}
```

- [ ] **Step 4: Implement iOS storage**

Use `NSUserDefaults.standardUserDefaults`, key `favorite_palettes_json`, `stringForKey`, and `setObject`. Return `false` only when an exception occurs. Implement time with `(NSDate().timeIntervalSince1970 * 1000.0).toLong()`.

- [ ] **Step 5: Compile both targets**

Run: `./gradlew :shared:compileAndroidMain :shared:compileKotlinIosSimulatorArm64`

Expected: both targets compile successfully.

- [ ] **Step 6: Commit adapters**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform
git commit -m "feat: persist favorite palettes on Android and iOS"
```

### Task 3: Favorites and palette restoration state

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesStateHolder.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGenerator.kt`
- Test: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesStateHolderTest.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGeneratorTest.kt`

**Interfaces:**
- Consumes: `FavoritePaletteRepository`, `PaletteStateHolder`, `PaletteGenerator`.
- Produces: `FavoritesUiState`, `FavoritesStateHolder.save(...)`, `remove(id)`, and `clearMessage()`.
- Produces: `PaletteGenerator.resolveEntries(markerIds)` and `PaletteStateHolder.restore(settings, entries)`.

- [ ] **Step 1: Write failing state tests**

Verify saving updates the list, duplicate/storage messages are exposed, removing updates state only on success, missing marker IDs are skipped, favorites with no valid marker are hidden, and restore preserves order while locking every slot:

```kotlin
@Test
fun restoreUsesSavedFiltersAndLocksEveryColor() {
    val entries = generator.resolveEntries(listOf("current-a", "current-b"))
    holder.restore(PaletteSettings(2, PaletteStyle.Summer, "set-24"), entries)
    assertEquals(PaletteStyle.Summer, holder.state.settings.style)
    assertEquals("set-24", holder.state.settings.setId)
    assertTrue(holder.state.slots.all { it.locked })
}
```

- [ ] **Step 2: Run focused tests and confirm failure**

Run: `./gradlew :shared:testAndroidHostTest --tests '*FavoritesStateHolderTest*' --tests '*PaletteGeneratorTest*'`

Expected: compilation fails because restoration and favorites state APIs do not exist.

- [ ] **Step 3: Implement state holders and restoration**

Use:

```kotlin
enum class FavoritesMessage { Saved, Duplicate, StorageError }

data class FavoritesUiState(
    val favorites: List<FavoritePalette> = emptyList(),
    val message: FavoritesMessage? = null,
)
```

`save` accepts the current `PaletteUiState` and optional name, returns early if slots are empty, and delegates a draft containing ordered current marker IDs. `restore` sets `PaletteUiState(settings, entries.map { PaletteSlot(it, locked = true) })`.

- [ ] **Step 4: Run focused tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*FavoritesStateHolderTest*' --tests '*PaletteGeneratorTest*'`

Expected: all focused tests pass.

- [ ] **Step 5: Commit state integration**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature
git commit -m "feat: add favorite palette state and restoration"
```

### Task 4: Favorites screens and localized save flow

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesScreen.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoriteDetailScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteScreen.kt`
- Modify: `shared/src/commonMain/composeResources/values/strings.xml`
- Modify: `shared/src/commonMain/composeResources/values-pt/strings.xml`

**Interfaces:**
- Consumes: favorites state and catalog-resolved `PaletteEntry` lists.
- Produces: `FavoritesScreen(favorites, entriesFor, onFavoriteSelected)`.
- Produces: `FavoriteDetailScreen(favorite, entries, onBack, onUse, onDelete)`.
- Extends: `PaletteScreen(..., onSavePalette)`.

- [ ] **Step 1: Add localized resources**

Add English and Portuguese strings for Favorites tab/title/empty state, save button/dialog/name field, saved/duplicate/error feedback, color count, use action, delete action, delete confirmation, confirm, and cancel. Keep sentence case and existing typography vocabulary.

- [ ] **Step 2: Implement Palette save dialog**

Show `Save` only when slots are non-empty. Open an `AlertDialog` with an optional `TextField` whose placeholder previews the next automatic name; submit the trimmed value or `null`. Display save feedback using a Material 3 `SnackbarHost` controlled by `FavoritesStateHolder.message`.

- [ ] **Step 3: Implement Favorites list**

Use the existing beige background and green accent. Each card displays the resolved name, count, and a clipped horizontal color strip in stored order. The empty state says palettes can be saved from the Palette tab.

- [ ] **Step 4: Implement favorite details and delete confirmation**

Render a larger color strip, marker cards with current code/name, `Use in Palette`, and a trash action. The trash action opens a confirmation dialog; confirmation invokes `onDelete` and returns only after successful removal.

- [ ] **Step 5: Compile shared UI**

Run: `./gradlew :shared:compileAndroidMain :shared:compileKotlinIosSimulatorArm64`

Expected: both shared UI targets compile.

- [ ] **Step 6: Commit favorite UI**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature shared/src/commonMain/composeResources
git commit -m "feat: add favorite palette screens"
```

### Task 5: Root navigation and end-to-end wiring

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/navigation/AppNavigator.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/navigation/AppNavigatorTest.kt`
- Modify: `ROADMAP.md`

**Interfaces:**
- Consumes: platform storage, repository, holders, Favorites screens, and palette restore API.
- Produces: `RootTab.Favorites` and `Destination.FavoriteDetail(favoriteId)`.

- [ ] **Step 1: Write favorite navigation tests**

```kotlin
@Test
fun opensAndClosesFavoriteDetail() {
    navigator.openFavoriteDetail("favorite-1")
    assertEquals(Destination.FavoriteDetail("favorite-1"), navigator.current)
    assertTrue(navigator.goBack())
    assertEquals(Destination.Search, navigator.current)
}
```

- [ ] **Step 2: Run navigation tests and confirm failure**

Run: `./gradlew :shared:testAndroidHostTest --tests '*AppNavigatorTest*'`

Expected: compilation fails because `FavoriteDetail` is not defined.

- [ ] **Step 3: Add favorite destination and root tab**

Extend `Destination`, its saveable state key, and `RootNavigationBar`. Use a heart outline text glyph consistent with the existing lightweight tab icons and the green selected indicator.

- [ ] **Step 4: Wire repository and screens in App**

Create storage with `rememberFavoritePaletteStorage()`, then remember the repository with `now = ::currentEpochMillis` and the holder per catalog/storage. Wire:

```kotlin
onUse = {
    val settings = PaletteSettings(favorite.size, favorite.style, favorite.setId)
    paletteHolder.restore(settings, paletteGenerator.resolveEntries(favorite.markerIds))
    navigator.goBack()
    selectedRootTabName = RootTab.Palette.name
}
```

Resolve display names in UI using `customName ?: "${stringResource(Res.string.palette_title)} ${favorite.automaticIndex}"`. Hide the bottom bar on favorite details, matching marker details/about.

- [ ] **Step 5: Update roadmap**

Mark favorite palettes as completed while keeping cloud sync, individual marker favorites, and advanced organization out of scope.

- [ ] **Step 6: Run navigation and full tests**

Run: `./gradlew :shared:allTests :androidApp:assembleDebug`

Expected: all shared Android/iOS tests pass and the Android debug APK is built.

- [ ] **Step 7: Validate the full iOS app build**

Run:

```bash
xcodebuild -quiet -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath /private/tmp/ohuhu-favorites-derived-data \
  CODE_SIGNING_ALLOWED=NO build
```

Expected: Xcode exits successfully.

- [ ] **Step 8: Validate on Android visually**

Install the debug APK and verify: empty state, optional naming, duplicate message, newest-first list, detail display, delete confirmation, persistence after force-stop, and reuse restoring all filters/colors as locked. Capture screenshots for the Favorites list and detail screen.

- [ ] **Step 9: Commit complete integration**

```bash
git add shared/src ROADMAP.md
git commit -m "feat: integrate favorite palettes"
```
