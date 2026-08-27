# Optional Palette Harmonies Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add optional analogous, complementary, and monochromatic palette generation while preserving random generation, filters, locks, persistence, and offline operation.

**Architecture:** Keep harmonic math in a focused pure common-code unit and let `PaletteGenerator` provide the already-filtered candidate pool. Extend palette settings additively so existing drafts and favorites decode as Random, then expose the mode through a compact two-row selector grid.

**Tech Stack:** Kotlin 2.4.10, Compose Multiplatform 1.11.1, kotlinx.serialization, kotlin.test, Android/iOS shared common code.

**Spec:** `docs/superpowers/specs/2026-08-26-optional-palette-harmonies-design.md`

## Global Constraints

- Random is the default and allows 3–8 generated colors.
- Analogous, Complementary, and Monochromatic allow 3–6 generated colors.
- Set, style, and collection filters are never relaxed.
- Every locked position is preserved; more than six locked colors prevents harmony activation.
- The first locked color is the base; otherwise select a new eligible base.
- A neutral locked base produces tonal variation instead of unstable hue relationships.
- Results remain random among strong candidates, unique by marker ID, offline, and localized in English and Portuguese.
- Preserve the untracked `outputs/` directory.

---

### Task 1: Harmonic targets and candidate selection

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteHarmonyGenerator.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteHarmonyGeneratorTest.kt`

**Interfaces:**
- Consumes: existing `PaletteEntry`, `PaletteSlot`, and `ColorMetrics`.
- Produces: `PaletteHarmony`, `HarmonyTarget`, `harmonyTargets(...)`, `circularHueDistance(...)`, and `generateHarmonySlots(...)` for Task 2.

- [ ] **Step 1: Write failing target tests**

```kotlin
class PaletteHarmonyGeneratorTest {
    @Test
    fun wrapsCircularHueDistance() {
        assertEquals(20.0, circularHueDistance(350.0, 10.0), 0.001)
    }

    @Test
    fun analogousTargetsExpandAroundBase() {
        val targets = harmonyTargets(
            harmony = PaletteHarmony.Analogous,
            base = ColorMetrics(lightness = .6, chroma = .12, hue = 10.0, saturation = .8),
            size = 6,
        )
        assertEquals(listOf(10.0, 350.0, 30.0, 330.0, 50.0, 310.0), targets.map { it.hue })
    }

    @Test
    fun complementaryTargetsCreateTwoClusters() {
        val targets = harmonyTargets(
            PaletteHarmony.Complementary,
            ColorMetrics(.6, .12, 10.0, .8),
            6,
        )
        assertEquals(listOf(10.0, 190.0, 355.0, 175.0, 25.0, 205.0), targets.map { it.hue })
    }

    @Test
    fun monochromaticTargetsVaryLightness() {
        val targets = harmonyTargets(
            PaletteHarmony.Monochromatic,
            ColorMetrics(.6, .12, 210.0, .8),
            6,
        )
        assertTrue(targets.drop(1).map { it.lightness }.distinct().size == 5)
        assertTrue(targets.all { circularHueDistance(it.hue, 210.0) == 0.0 })
    }
}
```

- [ ] **Step 2: Run tests and verify the missing API failure**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*PaletteHarmonyGeneratorTest'
```

Expected: compilation fails because `PaletteHarmony`, `HarmonyTarget`, and target functions do not exist.

- [ ] **Step 3: Implement harmony types and exact targets**

```kotlin
enum class PaletteHarmony { None, Analogous, Complementary, Monochromatic }

internal data class HarmonyTarget(
    val hue: Double,
    val lightness: Double,
    val chroma: Double,
)

internal fun circularHueDistance(left: Double, right: Double): Double {
    val difference = kotlin.math.abs(left - right) % 360.0
    return minOf(difference, 360.0 - difference)
}

internal fun harmonyTargets(
    harmony: PaletteHarmony,
    base: ColorMetrics,
    size: Int,
): List<HarmonyTarget> {
    require(harmony != PaletteHarmony.None)
    require(size in 3..6)
    val hueOffsets = when (harmony) {
        PaletteHarmony.Analogous -> listOf(0.0, -20.0, 20.0, -40.0, 40.0, -60.0)
        PaletteHarmony.Complementary -> listOf(0.0, 180.0, -15.0, 165.0, 15.0, 195.0)
        PaletteHarmony.Monochromatic -> List(6) { 0.0 }
        PaletteHarmony.None -> error("Random palettes do not use harmonic targets")
    }
    val lightnessOffsets = listOf(0.0, .10, -.10, .18, -.18, .05)
    val monoLevels = listOf(.18, .32, .46, .60, .74, .88)
        .sortedByDescending { kotlin.math.abs(it - base.lightness) }
    return List(size) { index ->
        HarmonyTarget(
            hue = (base.hue + hueOffsets[index] + 360.0) % 360.0,
            lightness = if (harmony == PaletteHarmony.Monochromatic && index > 0) {
                monoLevels[index - 1]
            } else {
                (base.lightness + lightnessOffsets[index]).coerceIn(0.0, 1.0)
            },
            chroma = base.chroma,
        )
    }
}
```

- [ ] **Step 4: Add failing selection tests**

Add tests using private `entry(code, hex, rgb)` helpers that assert:

```kotlin
@Test
fun selectionPreservesLockedIndicesAndUniqueMarkerIds() {
    val base = entry("R1", "#E53935", 229, 57, 53)
    val locked = listOf(PaletteSlot(base, locked = true))
    val result = generateHarmonySlots(
        harmony = PaletteHarmony.Complementary,
        size = 4,
        previous = locked,
        candidates = colorfulEntries,
        random = Random(7),
    )
    assertEquals(base.marker.id, result.first().entry.marker.id)
    assertEquals(result.size, result.distinctBy { it.entry.marker.id }.size)
}

@Test
fun neutralLockedBaseUsesTonalTargets() {
    val grey = entry("N1", "#777777", 119, 119, 119)
    val result = generateHarmonySlots(
        PaletteHarmony.Complementary,
        3,
        listOf(PaletteSlot(grey, locked = true)),
        neutralEntries,
        Random(1),
    )
    assertTrue(result.all { it.entry.metrics.chroma < .025 })
}
```

Define the helper in the test file so the candidate metrics use the production conversion:

```kotlin
private fun entry(code: String, hex: String, red: Int, green: Int, blue: Int): PaletteEntry {
    val marker = MarkerIdentity(
        id = "ohuhu_current:${code.lowercase()}",
        system = MarkerSystem.OhuhuCurrent,
        code = code,
        name = code,
        reviewStatus = ReviewStatus.Verified,
        sourceOnly = false,
    )
    val color = OhuhuColor(
        id = "color:$code",
        currentMarkerId = marker.id,
        formerMarkerId = "former:$code",
        hex = hex,
        rgb = Rgb(red, green, blue),
        cmyk = Cmyk(0, 0, 0, 0),
        brightness = (red + green + blue) / 3.0,
        reviewStatus = ReviewStatus.Verified,
    )
    return PaletteEntry(marker, color, color.colorMetrics())
}
```

- [ ] **Step 5: Implement ranked randomized selection**

Add:

```kotlin
internal fun generateHarmonySlots(
    harmony: PaletteHarmony,
    size: Int,
    previous: List<PaletteSlot>,
    candidates: List<PaletteEntry>,
    random: Random,
): List<PaletteSlot>
```

Implementation rules:

1. Map locked slots by index and reserve their marker IDs.
2. Use locked index `0` as base; otherwise select a base from candidates. For Analogous and Complementary, prefer candidates with `chroma >= .025` when that subset is non-empty.
3. If the base has `chroma < .025`, use Monochromatic lightness targets, set target chroma to `0.0`, and mark the run as a neutral fallback.
4. Build targets with `harmonyTargets`.
5. At each unlocked index, remove already-selected marker IDs. Prefer candidates whose OKLCh polar distance from every selected color is at least `.035`; fall back to the full remaining pool when that subset is empty.
6. Score candidates with mode-specific weights:

```kotlin
val hueWeight = when {
    neutralFallback -> 0.0
    effectiveHarmony == PaletteHarmony.Monochromatic -> 4.5
    else -> 3.0
}
val lightnessWeight = if (
    neutralFallback || effectiveHarmony == PaletteHarmony.Monochromatic
) 1.8 else 1.2

hueWeight * (circularHueDistance(metrics.hue, target.hue) / 180.0) +
    lightnessWeight * abs(metrics.lightness - target.lightness) +
    0.8 * abs(metrics.chroma - target.chroma)
```

7. Sort by score, take the best `minOf(5, remaining.size)`, and choose one with `random.nextInt(window.size)`.
8. Stop when no candidate remains; return the partial list so existing insufficient-color handling applies.

- [ ] **Step 6: Run focused tests**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*PaletteHarmonyGeneratorTest'
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteHarmonyGenerator.kt shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteHarmonyGeneratorTest.kt
git commit -m "feat: add palette harmony engine"
```

---

### Task 2: Generator, locks, and dynamic size limits

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGenerator.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGeneratorTest.kt`

**Interfaces:**
- Consumes: `PaletteHarmony` and `generateHarmonySlots(...)` from Task 1.
- Produces: `PaletteSettings.harmony`, `PaletteStateHolder.updateHarmony(...)`, `PaletteSettings.maximumColors`, and `PaletteMessage.TooManyLockedForHarmony` for persistence and UI tasks.

- [ ] **Step 1: Write failing state and integration tests**

```kotlin
@Test
fun generatedPaletteSizeNeverDropsBelowThree() {
    val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(1))
    holder.updateSize(1)
    assertEquals(3, holder.state.settings.size)
}

@Test
fun harmonyCapsSizeAtSixAndClearsUnlockedColors() {
    val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(1))
    holder.updateSize(8)
    holder.generate()
    holder.updateHarmony(PaletteHarmony.Analogous)
    assertEquals(6, holder.state.settings.size)
    assertEquals(PaletteHarmony.Analogous, holder.state.settings.harmony)
    assertTrue(holder.state.slots.isEmpty())
}

@Test
fun rejectsHarmonyWhenSevenColorsAreLocked() {
    val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(1))
    (1..7).forEach { holder.addLocked("ohuhu_current:c$it") }
    holder.updateHarmony(PaletteHarmony.Complementary)
    assertEquals(PaletteHarmony.None, holder.state.settings.harmony)
    assertEquals(PaletteMessage.TooManyLockedForHarmony, holder.state.message)
    assertEquals(7, holder.state.slots.size)
}

@Test
fun harmonicGenerationKeepsFiltersAndLockedSlots() {
    val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(4))
    holder.updateHarmony(PaletteHarmony.Monochromatic)
    holder.updateSize(5)
    holder.addLocked("ohuhu_current:c1")
    holder.generate()
    assertEquals("ohuhu_current:c1", holder.state.slots.first().entry.marker.id)
    assertTrue(holder.state.slots.first().locked)
    assertEquals(5, holder.state.slots.distinctBy { it.entry.marker.id }.size)
}
```

Update existing holder tests that intentionally request sizes `1` or `2` to expect the new minimum setting of `3`. Direct `PaletteGenerator.generate` tests may continue using smaller sizes when they are isolating filtering rather than UI/state limits. Update the favorite restoration test with a saved size below three to assert that state is normalized to `3` while its existing entries remain locked.

- [ ] **Step 2: Run tests and verify failure**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*PaletteGeneratorTest'
```

Expected: compilation fails for missing harmony settings and message.

- [ ] **Step 3: Extend settings and state rules**

Add `harmony: PaletteHarmony = PaletteHarmony.None` to `PaletteSettings` and:

```kotlin
val PaletteSettings.maximumColors: Int
    get() = if (harmony == PaletteHarmony.None) 8 else 6

fun updateHarmony(harmony: PaletteHarmony) {
    if (harmony != PaletteHarmony.None && state.slots.count(PaletteSlot::locked) > 6) {
        state = state.copy(message = PaletteMessage.TooManyLockedForHarmony)
        return
    }
    val settings = state.settings.copy(
        harmony = harmony,
        size = state.settings.size.coerceIn(3, if (harmony == PaletteHarmony.None) 8 else 6),
    )
    updateFilter(settings)
}
```

Update `updateSize` to coerce within `maxOf(3, lockedCount)..settings.maximumColors`. Use `settings.maximumColors` in `addLocked` and `restore`. Add `TooManyLockedForHarmony` to `PaletteMessage`.

- [ ] **Step 4: Delegate filtered candidates to the harmony engine**

Keep the current filter sequence in `PaletteGenerator.generate`. Materialize the filtered candidates as a list. When `settings.harmony == None`, preserve the current shuffled iterator path exactly. Otherwise call:

```kotlin
generateHarmonySlots(
    harmony = settings.harmony,
    size = settings.size,
    previous = previous,
    candidates = candidates,
    random = random,
)
```

Do not remove locked IDs before passing candidates; `generateHarmonySlots` owns uniqueness and locked-ID exclusion.

- [ ] **Step 5: Run palette tests**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*PaletteGeneratorTest' --tests '*PaletteHarmonyGeneratorTest'
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGenerator.kt shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGeneratorTest.kt
git commit -m "feat: generate palettes with optional harmonies"
```

---

### Task 3: Draft and favorite persistence

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteDraftRepository.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteGenerator.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritePaletteModels.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritePaletteRepository.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteDraftRepositoryTest.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritePaletteRepositoryTest.kt`
- Modify: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoritesStateHolderTest.kt`

**Interfaces:**
- Consumes: `PaletteSettings.harmony` from Task 2.
- Produces: additive JSON persistence and favorite restoration of `PaletteHarmony`.

- [ ] **Step 1: Write failing compatibility and round-trip tests**

Add a `DraftMemoryStorage(initialValue: String? = null)` constructor and tests:

```kotlin
@Test
fun oldDraftWithoutHarmonyDefaultsToRandom() {
    val oldJson = """{"schemaVersion":1,"size":5,"style":"All","setId":null,"collectionOnly":false,"slots":[]}"""
    val repository = PaletteDraftRepository(DraftMemoryStorage(initialValue = oldJson))
    assertEquals(PaletteHarmony.None, repository.draft.harmony)
}

@Test
fun persistsSelectedHarmony() {
    val storage = DraftMemoryStorage()
    PaletteDraftRepository(storage).replace(PaletteDraftEnvelope(harmony = PaletteHarmony.Analogous))
    assertEquals(PaletteHarmony.Analogous, PaletteDraftRepository(storage).draft.harmony)
}
```

Extend the favorite repository round-trip assertion:

```kotlin
assertEquals(PaletteHarmony.Complementary, reloaded.favorites.first().harmony)
```

Add a raw version-1 favorite JSON without `harmony` and assert it decodes as `PaletteHarmony.None`.

- [ ] **Step 2: Run persistence tests and verify failure**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*PaletteDraftRepositoryTest' --tests '*FavoritePaletteRepositoryTest' --tests '*FavoritesStateHolderTest'
```

Expected: compilation fails because persistence models do not contain harmony.

- [ ] **Step 3: Add backward-compatible serialized fields**

Add `val harmony: PaletteHarmony = PaletteHarmony.None` to `PaletteDraftEnvelope` and `FavoritePalette`. Keep `schemaVersion = 1` because the field is additive and has a default.

Map the value in both directions:

```kotlin
// PaletteUiState.toDraft / loadState
harmony = settings.harmony

// FavoritePaletteRepository.save
harmony = draft.settings.harmony
```

In `App.kt`, include `harmony = favorite.harmony` when restoring a favorite into `PaletteSettings`.

- [ ] **Step 4: Run persistence and restoration tests**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*PaletteDraftRepositoryTest' --tests '*FavoritePaletteRepositoryTest' --tests '*FavoritesStateHolderTest'
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/palette shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites
git commit -m "feat: persist palette harmony settings"
```

---

### Task 4: Compact selector grid and localized feedback

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteScreen.kt`
- Modify: `shared/src/commonMain/composeResources/values/strings.xml`
- Modify: `shared/src/commonMain/composeResources/values-pt/strings.xml`

**Interfaces:**
- Consumes: `PaletteHarmony`, `PaletteSettings.maximumColors`, `PaletteStateHolder.updateHarmony`, and `PaletteMessage.TooManyLockedForHarmony`.
- Produces: compact 2×2 selector UI, dynamic size options, translated harmony labels, and disabled saving below three colors.

- [ ] **Step 1: Add localized strings**

English:

```xml
<string name="palette_harmony">Harmony</string>
<string name="harmony_random">Random</string>
<string name="harmony_analogous">Analogous</string>
<string name="harmony_complementary">Complementary</string>
<string name="harmony_monochromatic">Monochromatic</string>
<string name="harmony_too_many_locked">Reduce the palette to six locked colors before choosing a harmony.</string>
```

Portuguese:

```xml
<string name="palette_harmony">Harmonia</string>
<string name="harmony_random">Aleatória</string>
<string name="harmony_analogous">Análoga</string>
<string name="harmony_complementary">Complementar</string>
<string name="harmony_monochromatic">Monocromática</string>
<string name="harmony_too_many_locked">Reduza a paleta para seis cores travadas antes de escolher uma harmonia.</string>
```

- [ ] **Step 2: Make `SelectionField` width-aware**

Add `modifier: Modifier = Modifier` and apply it to its `Surface` instead of hard-coding `Modifier.fillMaxWidth()`. Keep the selected value to one line:

```kotlin
Text(
    text = value,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    style = MaterialTheme.typography.bodyLarge,
)
```

- [ ] **Step 3: Build the two-row selector grid**

Replace the four separate selector items with one `Column` item:

```kotlin
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectionField(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.palette_size),
            value = state.settings.size.toString(),
            options = (3..state.settings.maximumColors).map { it to it.toString() },
            selected = state.settings.size,
            onSelected = holder::updateSize,
        )
        SelectionField(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.palette_style),
            value = stringResource(state.settings.style.labelResource()),
            options = PaletteStyle.entries.map { it to stringResource(it.labelResource()) },
            selected = state.settings.style,
            onSelected = holder::updateStyle,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectionField(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.palette_harmony),
            value = stringResource(state.settings.harmony.labelResource()),
            options = PaletteHarmony.entries.map { it to stringResource(it.labelResource()) },
            selected = state.settings.harmony,
            onSelected = holder::updateHarmony,
        )
        SelectionField(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.palette_set),
            value = sets.firstOrNull { it.id == state.settings.setId }?.name ?: stringResource(Res.string.all_sets),
            options = listOf(null to stringResource(Res.string.all_sets)) + sets.map { it.id to it.name },
            selected = state.settings.setId,
            onSelected = holder::updateSet,
        )
    }
}
```

- [ ] **Step 4: Wire feedback and minimum saving state**

Map `TooManyLockedForHarmony` to the new snackbar string. Set the favorite `OutlinedButton` to `enabled = state.slots.size >= 3`; keep `FavoritesStateHolder` validation as a second boundary.

- [ ] **Step 5: Compile both UI targets**

Run:

```bash
./gradlew :shared:compileAndroidMain :shared:compileKotlinIosSimulatorArm64
```

Expected: both targets compile successfully.

- [ ] **Step 6: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteScreen.kt shared/src/commonMain/composeResources
git commit -m "feat: add compact harmony controls"
```

---

### Task 5: Roadmap and complete verification

**Files:**
- Modify: `ROADMAP.md`

**Interfaces:**
- Consumes: completed harmony implementation from Tasks 1–4.
- Produces: accurate completed roadmap and a verified Android/iOS build.

- [ ] **Step 1: Mark optional harmonies completed**

Move `Harmonias opcionais` above `Evoluções futuras`, mark it `— concluída`, and record:

- Random remains default with 3–8 colors.
- Analogous, Complementary, and Monochromatic use 3–6 colors.
- The first locked color acts as the base.
- Filters and every lock remain respected.
- Neutral bases use tonal fallback.

- [ ] **Step 2: Run catalog verification**

Run:

```bash
python3 -m unittest discover -s tools/catalog/tests -v
```

Expected: all catalog tests pass.

- [ ] **Step 3: Run full application verification**

Run:

```bash
./gradlew :shared:allTests :androidApp:assembleDebug :shared:compileKotlinIosArm64
```

Expected: shared Android/iOS tests pass, Android debug APK assembles, and the iOS device target compiles.

- [ ] **Step 4: Confirm repository scope**

Run:

```bash
git diff --check
git status --short
```

Expected: only the intended harmony and roadmap files are modified; `outputs/` remains untracked and untouched.

- [ ] **Step 5: Commit**

```bash
git add ROADMAP.md
git commit -m "docs: complete optional harmonies roadmap item"
```
