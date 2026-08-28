# Photo Dominant Colors Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let users choose an image or take a photo, extract up to eight dominant colors offline, and open the closest distinct Ohuhu markers from a horizontal result palette.

**Architecture:** Native Android and iOS adapters acquire and normalize an image into encoded preview bytes plus a bounded ARGB pixel buffer. Pure common code applies deterministic median-cut quantization, maps dominant colors through the existing CIEDE2000 finder, and owns transient UI state; Compose common code renders the source sheet, preview, comparison cards, and feedback.

**Tech Stack:** Kotlin 2.4.10, Compose Multiplatform 1.11.1, AndroidX Activity 1.13.0, Android ImageDecoder/BitmapFactory/FileProvider, iOS PhotosUI/UIKit, kotlinx.coroutines, kotlin.test.

**Spec:** `docs/superpowers/specs/2026-08-28-photo-dominant-colors-design.md`

## Global Constraints

- Manual HEX search remains unchanged and independent from photo results.
- Gallery/Photos and Camera are both supported on Android and iOS.
- Analysis covers the complete image; cropping and pixel picking are out of scope.
- Median cut returns at most eight colors ordered by pixel population, with no chromatic preference.
- Transparent pixels with alpha below 128 are ignored.
- Duplicate closest-marker IDs are removed without selecting substitute markers.
- Photos, pixels, and results are transient, offline, and never serialized.
- No percentages are displayed.
- User-facing copy is localized in English and Portuguese.
- Preserve the untracked `outputs/` directory.

---

### Task 1: Deterministic median-cut quantization

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/DominantColorExtractor.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/DominantColorExtractorTest.kt`

**Interfaces:**
- Consumes: packed ARGB pixels from later platform adapters.
- Produces: `DominantColor`, `extractDominantColors(...)`, and `DominantColor.hex` for Task 2.

- [ ] **Step 1: Write failing extraction tests**

```kotlin
class DominantColorExtractorTest {
    @Test
    fun ordersQuantizedColorsByPopulation() {
        val pixels = IntArray(6) { argb(255, 240, 20, 30) } +
            IntArray(3) { argb(255, 20, 40, 230) } +
            intArrayOf(argb(255, 120, 120, 120))

        val result = extractDominantColors(pixels, limit = 3)

        assertEquals(listOf(6, 3, 1), result.map(DominantColor::pixelCount))
        assertEquals(listOf("#F0141E", "#1428E6", "#787878"), result.map(DominantColor::hex))
    }

    @Test
    fun ignoresPixelsBelowTheAlphaThreshold() {
        val result = extractDominantColors(
            intArrayOf(argb(127, 255, 0, 0), argb(255, 0, 255, 0)),
            limit = 8,
        )

        assertEquals(listOf("#00FF00"), result.map(DominantColor::hex))
    }

    @Test
    fun returnsNoColorsForAnAllTransparentImage() {
        assertTrue(extractDominantColors(intArrayOf(0x00000000, 0x7FFFFFFF.toInt())).isEmpty())
    }

    @Test
    fun returnsOneRepresentativeForAUniformImage() {
        val result = extractDominantColors(IntArray(20) { argb(255, 10, 20, 30) })

        assertEquals(listOf(DominantColor(10, 20, 30, 20)), result)
    }

    @Test
    fun mergesNearbyShadesWhenTheLimitForcesACluster() {
        val pixels = IntArray(4) { argb(255, 20, 40, 230) } +
            IntArray(2) { argb(255, 200, 20, 20) } +
            IntArray(2) { argb(255, 210, 20, 20) }

        val result = extractDominantColors(pixels, limit = 2)

        assertEquals(listOf("#1428E6", "#CD1414"), result.map(DominantColor::hex))
    }
}

private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
    (alpha shl 24) or (red shl 16) or (green shl 8) or blue
```

- [ ] **Step 2: Run the focused test and confirm the missing API failure**

Run:

```bash
./gradlew :shared:testAndroidHostTest --tests '*DominantColorExtractorTest'
```

Expected: compilation fails because `DominantColor` and `extractDominantColors` do not exist.

- [ ] **Step 3: Implement the weighted histogram and median-cut boxes**

Create these public common interfaces:

```kotlin
data class DominantColor(
    val red: Int,
    val green: Int,
    val blue: Int,
    val pixelCount: Int,
) {
    val hex: String
        get() = "#" + listOf(red, green, blue).joinToString("") {
            it.toString(16).uppercase().padStart(2, '0')
        }
}

fun extractDominantColors(
    argbPixels: IntArray,
    limit: Int = 8,
    alphaThreshold: Int = 128,
): List<DominantColor>
```

Use an internal `WeightedRgb(red, green, blue, count)` histogram so repeated pixels are not copied between boxes. Each `ColorBox` must calculate channel ranges, total population, and `splitScore = population.toLong() * maxRange`. Repeatedly split the splittable box with the greatest score. Sort its weighted colors by the greatest-range channel and choose the non-empty split boundary whose cumulative population is closest to half the box population; this avoids creating an empty side when one histogram entry is dominant. Stop at `limit.coerceIn(0, 8)` boxes or when every box has a zero channel range. Calculate each representative with population-weighted channel averages, rounded to the nearest integer, then sort by descending `pixelCount` with HEX as a deterministic tie-breaker.

- [ ] **Step 4: Run the focused tests**

```bash
./gradlew :shared:testAndroidHostTest --tests '*DominantColorExtractorTest'
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/DominantColorExtractor.kt shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/DominantColorExtractorTest.kt
git commit -m "feat: extract dominant photo colors"
```

---

### Task 2: Photo matching and transient state

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoSourceModels.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoPaletteAnalyzer.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoPaletteStateHolder.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoPaletteAnalyzerTest.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoPaletteStateHolderTest.kt`

**Interfaces:**
- Consumes: `extractDominantColors(...)` and `NearestColorFinder.find(...)`.
- Produces: native acquisition models, photo-to-marker analysis, and `PhotoPaletteUiState` for Tasks 3–5.

- [ ] **Step 1: Write failing analyzer tests**

Define fixtures with three extracted colors where the two most dominant colors both resolve to the same catalog marker. Inject the extractor so the test controls dominance independently of median cut:

```kotlin
@Test
fun keepsDominanceOrderAndDropsDuplicateMarkersWithoutSubstitution() {
    val colors = listOf(
        DominantColor(250, 20, 20, 60),
        DominantColor(245, 25, 25, 30),
        DominantColor(20, 40, 240, 10),
    )
    val analyzer = PhotoPaletteAnalyzer(
        finder = NearestColorFinder(photoCatalog()),
        extractor = { _, _ -> colors },
    )

    val result = assertIs<PhotoPaletteAnalysisResult.Success>(
        analyzer.analyze(intArrayOf(0xFFFFFFFF.toInt())),
    )
    val matches = result.matches

    assertEquals(listOf("#FA1414", "#1428F0"), matches.map { it.sourceColor.hex })
    assertEquals(matches.size, matches.distinctBy { it.marker.currentMarker.id }.size)
}
```

Also assert that an empty extracted list returns `PhotoPaletteAnalysisResult.NoUsablePixels`.

Define this deterministic fixture in the test file; it makes both similar red source colors resolve to `R1` while blue resolves to `B1` through the real `NearestColorFinder`:

```kotlin
private fun photoCatalog(): Catalog {
    val red = MarkerIdentity(
        id = "ohuhu_current:r1",
        system = MarkerSystem.OhuhuCurrent,
        code = "R1",
        name = "Red",
        reviewStatus = ReviewStatus.Verified,
        sourceOnly = false,
    )
    val blue = MarkerIdentity(
        id = "ohuhu_current:b1",
        system = MarkerSystem.OhuhuCurrent,
        code = "B1",
        name = "Blue",
        reviewStatus = ReviewStatus.Verified,
        sourceOnly = false,
    )
    fun color(id: String, marker: MarkerIdentity, hex: String, rgb: Rgb) = OhuhuColor(
        id = id,
        currentMarkerId = marker.id,
        formerMarkerId = "",
        hex = hex,
        rgb = rgb,
        cmyk = Cmyk(0, 0, 0, 0),
        brightness = 0.0,
        reviewStatus = ReviewStatus.Verified,
    )

    return Catalog(
        metadata = CatalogMetadata(1, "photo-test", "test", emptyList()),
        markers = listOf(red, blue),
        ohuhuColors = listOf(
            color("red", red, "#F0141E", Rgb(240, 20, 30)),
            color("blue", blue, "#1428E6", Rgb(20, 40, 230)),
        ),
        matches = emptyList(),
        markerSets = emptyList(),
        setMemberships = emptyList(),
    )
}
```

- [ ] **Step 2: Run the analyzer tests and confirm failure**

```bash
./gradlew :shared:testAndroidHostTest --tests '*PhotoPaletteAnalyzerTest'
```

Expected: compilation fails because the photo analyzer API is missing.

- [ ] **Step 3: Add acquisition and analysis models**

```kotlin
enum class PhotoSourceKind { Gallery, Camera }

data class PhotoImage(
    val encodedPreview: ByteArray,
    val width: Int,
    val height: Int,
    val argbPixels: IntArray,
)

sealed interface PhotoSourceResult {
    data class Selected(val image: PhotoImage) : PhotoSourceResult
    data object Cancelled : PhotoSourceResult
    data object PermissionDenied : PhotoSourceResult
    data object Unavailable : PhotoSourceResult
    data object Failed : PhotoSourceResult
}

data class PhotoPaletteMatch(
    val sourceColor: DominantColor,
    val marker: NearestColorMatch,
)

sealed interface PhotoPaletteAnalysisResult {
    data class Success(val matches: List<PhotoPaletteMatch>) : PhotoPaletteAnalysisResult
    data object NoUsablePixels : PhotoPaletteAnalysisResult
}
```

Implement:

```kotlin
class PhotoPaletteAnalyzer(
    private val finder: NearestColorFinder,
    private val extractor: (IntArray, Int) -> List<DominantColor> = { pixels, limit ->
        extractDominantColors(pixels, limit)
    },
) {
    fun analyze(argbPixels: IntArray): PhotoPaletteAnalysisResult
}
```

Call the extractor with limit `8`, call `finder.find(color.hex, limit = 1)` for each dominant color, keep the single match from `NearestColorResult.Success`, then `distinctBy { it.marker.currentMarker.id }` without backfilling.

- [ ] **Step 4: Run analyzer tests**

```bash
./gradlew :shared:testAndroidHostTest --tests '*PhotoPaletteAnalyzerTest'
```

Expected: PASS.

- [ ] **Step 5: Write failing state tests**

```kotlin
@Test
fun cancellationPreservesTheCurrentPhotoAndMatches() = runBlocking {
    val holder = photoHolder()
    holder.accept(PhotoSourceResult.Selected(photoImage(redPixels)))
    val before = holder.state

    holder.accept(PhotoSourceResult.Cancelled)

    assertContentEquals(before.encodedPreview, holder.state.encodedPreview)
    assertEquals(before.matches, holder.state.matches)
}

@Test
fun removingPhotoDoesNotChangeManualHexStateBecauseItIsNotOwnedHere() = runBlocking {
    val holder = photoHolder()
    holder.accept(PhotoSourceResult.Selected(photoImage(redPixels)))

    holder.removePhoto()

    assertEquals(PhotoPaletteUiState(), holder.state)
}

@Test
fun sourceFailuresPreserveResultsAndExposeFeedback() = runBlocking {
    val holder = photoHolder()
    holder.accept(PhotoSourceResult.Selected(photoImage(redPixels)))
    val matches = holder.state.matches

    holder.accept(PhotoSourceResult.PermissionDenied)

    assertEquals(matches, holder.state.matches)
    assertEquals(PhotoPaletteMessage.PermissionDenied, holder.state.message)
}
```

Define the state-test fixtures explicitly:

```kotlin
private val redPixels = IntArray(4) { 0xFFF0141E.toInt() }

private fun photoImage(pixels: IntArray) = PhotoImage(
    encodedPreview = byteArrayOf(1, 2, 3),
    width = 2,
    height = 2,
    argbPixels = pixels,
)

private fun photoHolder() = PhotoPaletteStateHolder(
    analyzer = PhotoPaletteAnalyzer(NearestColorFinder(photoCatalog())),
    analysisDispatcher = Dispatchers.Unconfined,
)
```

- [ ] **Step 6: Implement transient state and background analysis**

```kotlin
enum class PhotoPaletteMessage { PermissionDenied, CameraUnavailable, InvalidImage }

data class PhotoPaletteUiState(
    val encodedPreview: ByteArray? = null,
    val isAnalyzing: Boolean = false,
    val matches: List<PhotoPaletteMatch> = emptyList(),
    val message: PhotoPaletteMessage? = null,
)

class PhotoPaletteStateHolder(
    private val analyzer: PhotoPaletteAnalyzer,
    private val analysisDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    var state by mutableStateOf(PhotoPaletteUiState())
        private set

    suspend fun accept(result: PhotoSourceResult)
    fun removePhoto()
    fun clearMessage()
}
```

For `Selected`, immediately publish the new valid preview with `isAnalyzing = true` and empty matches, then run `analyzer.analyze` inside `runCatching { withContext(analysisDispatcher) { ... } }`. Publish matches for `Success`; map `NoUsablePixels` and thrown decoding/analysis exceptions to `InvalidImage` with `isAnalyzing = false`. `Cancelled` is a no-op. Other source results only update `message`, preserving preview and matches. `removePhoto()` restores the default state. Do not store or reference the manual HEX query in this holder.

- [ ] **Step 7: Run all photo common tests**

```bash
./gradlew :shared:testAndroidHostTest --tests '*PhotoPalette*Test' --tests '*DominantColorExtractorTest'
```

Expected: PASS.

- [ ] **Step 8: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/photo
git commit -m "feat: match photo colors to markers"
```

---

### Task 3: Android Gallery and Camera acquisition

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/PhotoSource.kt`
- Create: `shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidPhotoSource.kt`
- Modify: `androidApp/src/main/res/xml/share_paths.xml`

**Interfaces:**
- Consumes: `PhotoSourceKind`, `PhotoSourceResult`, and `PhotoImage` from Task 2.
- Produces: `rememberPhotoSource(...)` and Android native acquisition for Task 5.

- [ ] **Step 1: Add the common platform contract**

```kotlin
interface PhotoSource {
    fun launch(kind: PhotoSourceKind)
}

@Composable
expect fun rememberPhotoSource(
    onResult: (PhotoSourceResult) -> Unit,
): PhotoSource
```

- [ ] **Step 2: Add a dedicated camera cache path**

Extend `share_paths.xml` without altering the existing export path:

```xml
<cache-path
    name="photo_capture"
    path="photo_capture/" />
```

Do not add `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, or `CAMERA` to the manifest. The system photo picker provides transient read access, and the external camera activity receives temporary URI grants from `TakePicture`.

- [ ] **Step 3: Implement Android launchers**

In `rememberPhotoSource`, create:

- `ActivityResultContracts.PickVisualMedia()` launched with `PickVisualMediaRequest(PickVisualMedia.ImageOnly)`;
- `ActivityResultContracts.TakePicture()` launched with a `FileProvider` URI for `cacheDir/photo_capture/capture.jpg`;
- a remembered coroutine scope that decodes successful URIs on `Dispatchers.Default` and calls the latest `onResult` through `rememberUpdatedState`.

Return `Cancelled` for a null gallery URI or a false camera result. Catch launcher/decode failures and return `Unavailable` for an unresolved camera activity or `Failed` for image decoding. Delete the camera file in a `finally` block after its URI has been decoded.

- [ ] **Step 4: Implement bounded decoding**

Add internal helpers in the same file:

```kotlin
private fun decodePhoto(context: Context, uri: Uri): PhotoImage?
private fun Bitmap.normalizedForExif(context: Context, uri: Uri): Bitmap
private fun Bitmap.scaledLongestEdge(maxEdge: Int): Bitmap
private fun Bitmap.toPhotoImage(): PhotoImage
```

Decode bounds before pixels and target a preview longest edge of `1024`. Use `ImageDecoder` on API 28+; use `BitmapFactory` plus framework `android.media.ExifInterface` orientation on API 26–27. Encode the normalized preview as JPEG quality `90`. Create a second bitmap with longest edge `256`, call `getPixels`, and return its packed ARGB buffer. Recycle only bitmaps not reused by the returned data.

- [ ] **Step 5: Compile Android and verify manifest merging**

```bash
./gradlew :shared:compileAndroidMain :androidApp:processDebugMainManifest :androidApp:assembleDebug
```

Expected: PASS, with the existing FileProvider containing both cache paths and no new broad media permission.

- [ ] **Step 6: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/PhotoSource.kt shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidPhotoSource.kt androidApp/src/main/res/xml/share_paths.xml
git commit -m "feat: acquire photos on Android"
```

---

### Task 4: iOS Photos and Camera acquisition

**Files:**
- Create: `shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosPhotoSource.kt`
- Modify: `iosApp/iosApp/Info.plist`

**Interfaces:**
- Consumes: the common `PhotoSource` expect contract and photo source models.
- Produces: the iOS `actual rememberPhotoSource(...)` used by Task 5.

- [ ] **Step 1: Add the camera usage description**

Add to `Info.plist`:

```xml
<key>NSCameraUsageDescription</key>
<string>Take a photo to find the closest Ohuhu marker colors.</string>
```

Do not add a Photos read-usage description: `PHPickerViewController` supplies selected content without full library access. Preserve the existing add-only description used by palette export.

- [ ] **Step 2: Implement a retained native coordinator**

Create `IosPhotoSource` as an `NSObject` implementing `PhotoSource`, `PHPickerViewControllerDelegateProtocol`, `UIImagePickerControllerDelegateProtocol`, and `UINavigationControllerDelegateProtocol`. Retain the coordinator with `remember`, keep the latest callback with `rememberUpdatedState`, and present from the top-most view controller using the same recursive presenter lookup already used by `IosPaletteImageDestination`.

For Gallery, configure `PHPickerConfiguration` with `selectionLimit = 1` and `filter = PHPickerFilter.imagesFilter`, present `PHPickerViewController`, dismiss in the delegate, and load image data using the result item provider. Empty results return `Cancelled`.

For Camera, first call `UIImagePickerController.isSourceTypeAvailable(.camera)`. Return `Unavailable` when false. Check `AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)`; request access when the status is not determined, continue presentation on the main queue when granted, and return `PermissionDenied` when denied or restricted. Configure the granted picker with `sourceType = .camera`, `mediaTypes = listOf(UTTypeImage.identifier)`, and return `Cancelled` from `imagePickerControllerDidCancel`.

- [ ] **Step 3: Normalize and decode iOS images**

When a picker supplies a `UIImage`, render it into a new upright image context so `imageOrientation` is applied. Bound the preview longest edge to `1024`, encode it with `UIImageJPEGRepresentation(..., 0.9)`, and use the encoded bytes both for common preview decoding and Skia-backed pixel extraction.

Decode the JPEG bytes with `org.jetbrains.skia.Image.makeFromEncoded`, scale to a maximum analysis edge of `256`, read the scaled bitmap pixels as packed ARGB, and return `PhotoImage`. Perform data loading and decoding asynchronously; invoke the common callback on the main queue. Return `PermissionDenied` when camera authorization is denied/restricted and `Failed` when the provider or decoder does not produce usable bytes.

- [ ] **Step 4: Compile iOS device and simulator targets**

```bash
./gradlew :shared:compileKotlinIosArm64 :shared:compileKotlinIosSimulatorArm64
```

Expected: PASS. The simulator path must compile and return `Unavailable` at runtime when Camera is selected.

- [ ] **Step 5: Commit**

```bash
git add shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosPhotoSource.kt iosApp/iosApp/Info.plist
git commit -m "feat: acquire photos on iOS"
```

---

### Task 5: Photo analysis interface and app wiring

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoPaletteSection.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/nearest/NearestColorSection.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Modify: `shared/src/commonMain/composeResources/values/strings.xml`
- Modify: `shared/src/commonMain/composeResources/values-pt/strings.xml`

**Interfaces:**
- Consumes: `PhotoPaletteUiState`, `PhotoSourceKind`, `PhotoSource`, and existing marker-detail navigation.
- Produces: the approved bottom sheet, preview, loading state, split-swatch cards, localized errors, replacement, removal, and detail navigation.

- [ ] **Step 1: Add English and Portuguese resources**

Add equivalent localized strings for:

```xml
<string name="photo_use_action">Use a photo</string>
<string name="photo_source_title">Choose a photo source</string>
<string name="photo_gallery_action">Choose from gallery</string>
<string name="photo_camera_action">Take a photo</string>
<string name="photo_colors_title">Colors found</string>
<string name="photo_replace_action">Replace photo</string>
<string name="photo_remove_action">Remove photo</string>
<string name="photo_analyzing">Finding dominant colors…</string>
<string name="photo_permission_denied">Camera permission was not granted.</string>
<string name="photo_camera_unavailable">Camera is not available on this device.</string>
<string name="photo_invalid">This image could not be analyzed.</string>
<string name="photo_comparison_hint">Photo color on the left, closest marker color on the right.</string>
```

Portuguese copy: `Usar uma foto`, `Escolha a origem da foto`, `Escolher da galeria`, `Tirar foto`, `Cores encontradas`, `Trocar foto`, `Remover foto`, `Encontrando cores dominantes…`, `A permissão da câmera não foi concedida.`, `A câmera não está disponível neste dispositivo.`, `Não foi possível analisar esta imagem.`, and `Cor da foto à esquerda; marcador mais próximo à direita.`

- [ ] **Step 2: Build `PhotoPaletteSection`**

The composable signature is:

```kotlin
@Composable
fun PhotoPaletteSection(
    state: PhotoPaletteUiState,
    onSourceSelected: (PhotoSourceKind) -> Unit,
    onRemovePhoto: () -> Unit,
    onMarkerSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
)
```

Render an `OutlinedButton` labeled **Use a photo** when no preview exists. Tapping it opens a `ModalBottomSheet` with Gallery and Camera list actions. With a preview, decode `encodedPreview` using `ByteArray.decodeToImageBitmap()`, show an image cropped inside a 220dp-high rounded surface, and show **Replace photo** and **Remove photo** as quiet text actions. Replace opens the same source sheet.

While `isAnalyzing`, show `LinearProgressIndicator` and the localized analyzing label. On success, show **Colors found**, the comparison hint once, and a `LazyRow` of 136dp-wide cards. Each card has a 176dp split swatch: left half uses `sourceColor.hex`, right half uses `marker.color.hex`; below it show the current marker code and name. The entire card opens `onMarkerSelected(marker.currentMarker.id)`. Do not render population or percentages.

Map `PhotoPaletteMessage` to a concise inline error using `MaterialTheme.colorScheme.error`. Show the existing nearest-color disclaimer below non-empty photo matches.

- [ ] **Step 3: Add the photo section to nearest-color UI**

Extend `NearestColorSection` with:

```kotlin
photoState: PhotoPaletteUiState,
onPhotoSourceSelected: (PhotoSourceKind) -> Unit,
onRemovePhoto: () -> Unit,
```

Place `PhotoPaletteSection` after the manual HEX search result, separated by spacing rather than a second heavy divider. Keep manual input, validation, action, and result rendering unchanged.

- [ ] **Step 4: Thread parameters through SearchScreen**

Add the same photo state and callbacks to `SearchScreen` and `LandingContent`. Continue showing the nearest/photo area only in the existing landing content so typed code/name search behavior does not change.

- [ ] **Step 5: Wire acquisition and analysis in App**

Inside `ReadyApp`:

```kotlin
val nearestColorFinder = remember(catalog) { NearestColorFinder(catalog) }
val nearestColorHolder = remember(nearestColorFinder) { NearestColorStateHolder(nearestColorFinder) }
val photoPaletteHolder = remember(nearestColorFinder) {
    PhotoPaletteStateHolder(PhotoPaletteAnalyzer(nearestColorFinder))
}
val photoScope = rememberCoroutineScope()
val photoSource = rememberPhotoSource { result ->
    photoScope.launch { photoPaletteHolder.accept(result) }
}
```

Pass `photoPaletteHolder.state`, `onRemovePhoto = photoPaletteHolder::removePhoto`, and:

```kotlin
onPhotoSourceSelected = { kind ->
    photoPaletteHolder.clearMessage()
    photoSource.launch(kind)
}
```

Reuse the existing `navigator.openDetail` callback for photo result cards. Do not modify `NearestColorStateHolder` or its query/result lifecycle.

- [ ] **Step 6: Compile and run shared tests**

```bash
./gradlew :shared:allTests :shared:compileAndroidMain :shared:compileKotlinIosSimulatorArm64
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/photo/PhotoPaletteSection.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/nearest/NearestColorSection.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/search/SearchScreen.kt shared/src/commonMain/composeResources
git commit -m "feat: find marker colors from photos"
```

---

### Task 6: Roadmap and complete verification

**Files:**
- Modify: `ROADMAP.md`

**Interfaces:**
- Consumes: the completed feature from Tasks 1–5.
- Produces: accurate roadmap status and verified Android/iOS artifacts.

- [ ] **Step 1: Mark photo dominant-color matching completed**

Move the photo item above future evolutions, mark it `— concluída`, and record:

- Gallery/Photos and Camera sources;
- up to eight dominant colors using offline median cut;
- closest distinct markers using the existing CIEDE2000 comparison;
- split photo/marker swatches and direct detail navigation;
- full-image analysis without percentages or persistence.

Keep cropping/manual pixel selection as a future evolution only if it is still useful; do not claim it exists.

- [ ] **Step 2: Run catalog verification**

```bash
python3 -m unittest discover -s tools/catalog/tests -v
```

Expected: all catalog tests pass.

- [ ] **Step 3: Run full application verification**

```bash
./gradlew :shared:allTests :androidApp:assembleDebug :shared:compileKotlinIosArm64 :shared:compileKotlinIosSimulatorArm64
```

Expected: shared Android/iOS tests pass, Android debug APK assembles, and both iOS targets compile.

- [ ] **Step 4: Perform native smoke tests**

On Android hardware or emulator with a camera-capable system app:

1. Choose an existing gallery image and confirm preview plus up to eight clickable marker cards.
2. Cancel a second gallery selection and confirm the first result remains.
3. Take a camera photo and confirm the result replaces the prior preview.
4. Remove the photo and confirm the manual HEX query/result remains unchanged.

On an iOS/iPadOS device:

1. Repeat Gallery/Photos and Camera success flows.
2. Deny camera permission and confirm localized feedback preserves prior results.

On an iOS simulator, select Camera and confirm the localized unavailable message.

- [ ] **Step 5: Commit roadmap**

```bash
git add ROADMAP.md
git commit -m "docs: complete photo color matching roadmap"
```
