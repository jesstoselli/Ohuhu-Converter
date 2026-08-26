# Palette Export and Sharing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Export any non-empty in-progress or favorite palette as a branded 1080×1350 PNG that can be saved to Photos/Gallery or shared through native Android and iOS interfaces.

**Architecture:** Common code owns export data, filename rules, deterministic Skia rendering, and result coordination. Small `expect`/`actual` platform adapters save or share PNG bytes; Compose screens own the modal bottom sheet, progress, and localized feedback.

**Tech Stack:** Kotlin 2.4.10, Compose Multiplatform 1.11.1, Material 3 1.11.0-alpha07, JetBrains Skia through Compose/Skiko, Android MediaStore/FileProvider, iOS Photos/UIKit.

**Spec:** `docs/superpowers/specs/2026-08-26-palette-export-sharing-design.md`

## Global Constraints

- Generate a deterministic PNG with exact dimensions `1080 × 1350` pixels and support one through eight colors.
- Keep marker order, current Ohuhu code, marker name, localized palette title, and localized paper-color disclaimer.
- Use the existing warm beige, dark neutral, and Ohuhu green identity.
- Save directly to Photos/Gallery and share through native platform interfaces.
- Work completely offline and never mutate palette, favorite, collection, or draft state.
- Keep temporary share files only as long as the native share flow requires.
- Provide English and Portuguese UI and exported-image copy.
- Do not add template selection, alternate formats, individual-marker export, cloud links, or the future photo color picker.

---

### Task 1: Export contract and safe filenames

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteExportModels.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteExportModelsTest.kt`

**Interfaces:**
- Consumes: existing `PaletteEntry`.
- Produces: `PaletteExportContent`, `PaletteExportColor`, `PaletteExportResult`, and `paletteExportFilename(title: String): String`.

- [ ] **Step 1: Write failing model and filename tests**

```kotlin
class PaletteExportModelsTest {
    @Test fun sanitizesFilename() {
        assertEquals("ohuhu-palette-summer-breeze.png", paletteExportFilename(" Summer  Breeze! "))
    }

    @Test fun fallsBackForBlankFilename() {
        assertEquals("ohuhu-palette.png", paletteExportFilename(" ❤❤ "))
    }

    @Test fun preservesOrderedColors() {
        val colors = listOf(
            PaletteExportColor("B05", "Robin Egg Blue", "#42C5D8"),
            PaletteExportColor("YR05", "Cotton Pearl", "#F6E3D3"),
        )
        assertEquals(colors, PaletteExportContent("Palette 1", "Digital colors may vary on paper.", colors).colors)
    }
}
```

- [ ] **Step 2: Run the test and confirm the missing export types fail compilation**

Run: `./gradlew :shared:testAndroidHostTest --tests '*PaletteExportModelsTest'`

Expected: FAIL because `PaletteExportContent` and `paletteExportFilename` do not exist.

- [ ] **Step 3: Implement the immutable export contract**

```kotlin
data class PaletteExportColor(val code: String, val name: String, val hex: String)

data class PaletteExportContent(
    val title: String,
    val disclaimer: String,
    val colors: List<PaletteExportColor>,
) {
    init { require(colors.size in 1..8) }
}

sealed interface PaletteExportResult {
    data object Saved : PaletteExportResult
    data object SharePresented : PaletteExportResult
    data object PermissionDenied : PaletteExportResult
    data object RenderFailed : PaletteExportResult
    data object PlatformFailed : PaletteExportResult
}

fun paletteExportFilename(title: String): String {
    val slug = title.lowercase()
        .map { if (it.isLetterOrDigit()) it else '-' }
        .joinToString("")
        .replace(Regex("-+"), "-")
        .trim('-')
        .take(64)
    return if (slug.isEmpty()) "ohuhu-palette.png" else "ohuhu-palette-$slug.png"
}
```

Add `PaletteEntry.toExportColor()` beside the models so UI integration maps the marker code, fallback name, and HEX exactly once.

- [ ] **Step 4: Run the focused tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*PaletteExportModelsTest'`

Expected: PASS.

- [ ] **Step 5: Commit the contract**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/export
git commit -m "feat: define palette export contract"
```

---

### Task 2: Deterministic common PNG renderer

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteImageRenderer.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteImageRendererTest.kt`

**Interfaces:**
- Consumes: `PaletteExportContent` from Task 1 and packaged logo/font resources.
- Produces: `class PaletteImageRenderer { suspend fun render(content: PaletteExportContent): ByteArray }`.

- [ ] **Step 1: Write failing renderer tests**

```kotlin
class PaletteImageRendererTest {
    @Test fun rendersDecodablePngAtExactSize() = runBlocking {
        val bytes = PaletteImageRenderer().render(content("#42C5D8"))
        assertContentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), bytes.take(4).toByteArray())
        val image = Image.makeFromEncoded(bytes)
        assertEquals(1080, image.width)
        assertEquals(1350, image.height)
    }

    @Test fun preservesColorOrderInTheMainStrip() = runBlocking {
        val bytes = PaletteImageRenderer().render(content("#FF0000", "#00FF00", "#0000FF"))
        val bitmap = Image.makeFromEncoded(bytes).toComposeImageBitmap().toPixelMap()
        assertEquals(Color.Red, bitmap[180, 370])
        assertEquals(Color.Green, bitmap[540, 370])
        assertEquals(Color.Blue, bitmap[900, 370])
    }
}
```

Use `kotlinx.coroutines.runBlocking`, already available through the shared Compose runtime dependency, so the test compiles for Android host and iOS simulator targets without a new dependency.

- [ ] **Step 2: Run the renderer test and confirm it fails**

Run: `./gradlew :shared:testAndroidHostTest --tests '*PaletteImageRendererTest'`

Expected: FAIL because `PaletteImageRenderer` does not exist.

- [ ] **Step 3: Implement fixed-coordinate Skia rendering**

Create a raster surface with `Surface.makeRasterN32Premul(1080, 1350)`, clear it to warm ivory, and render in this order:

```kotlin
private const val WIDTH = 1080
private const val HEIGHT = 1350

suspend fun render(content: PaletteExportContent): ByteArray {
    val surface = Surface.makeRasterN32Premul(WIDTH, HEIGHT)
    val canvas = surface.canvas
    canvas.clear(0xFFFFFBF3.toInt())
    drawHeader(canvas, content.title, loadLogo(), loadTypefaces())
    drawColorStrip(canvas, content.colors, top = 300f, height = 250f)
    drawMarkerGrid(canvas, content.colors, top = 620f, columns = 2)
    drawDisclaimer(canvas, content.disclaimer, baseline = 1285f)
    return requireNotNull(
        surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG, 100)
    ).bytes
}
```

Load `drawable/ohuhu_logo.webp`, `font/bricolage_grotesque.ttf`, `font/source_sans_3.ttf`, and `font/jetbrains_mono.ttf` through `Res.readBytes`. Use `Image.makeFromEncoded`, `Typeface.makeFromData`, `Font`, `Paint`, and `Canvas.drawString`. Parse HEX locally to an opaque Skia color. Divide the strip width equally in list order. Use two grid columns and up to four rows; truncate marker names with an ellipsis only when measured width exceeds the available column width.

- [ ] **Step 4: Run renderer and export-model tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*PaletteExport*Test'`

Expected: PASS with decoded size `1080 × 1350` and ordered strip samples.

- [ ] **Step 5: Commit the renderer**

```bash
git add gradle/libs.versions.toml shared/build.gradle.kts shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteImageRenderer.kt shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteImageRendererTest.kt
git commit -m "feat: render palette export images"
```

---

### Task 3: Export coordinator and platform boundary

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteExportCoordinator.kt`
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/PaletteImageDestination.kt`
- Create: `shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteExportCoordinatorTest.kt`

**Interfaces:**
- Consumes: `PaletteImageRenderer`, `PaletteExportContent`, and filename function.
- Produces: `PaletteImageDestination`, `rememberPaletteImageDestination()`, `PaletteExportCoordinator.save`, and `PaletteExportCoordinator.share`.

- [ ] **Step 1: Write failing coordinator tests with fakes**

```kotlin
class PaletteExportCoordinatorTest {
    @Test fun savePassesRenderedPngAndFilenameToPlatform() = runBlocking {
        val destination = RecordingDestination(saveResult = PaletteExportResult.Saved)
        val coordinator = PaletteExportCoordinator(FakeRenderer(byteArrayOf(1, 2, 3)), destination)
        assertEquals(PaletteExportResult.Saved, coordinator.save(content("Palette 1")))
        assertEquals("ohuhu-palette-palette-1.png", destination.savedFilename)
        assertContentEquals(byteArrayOf(1, 2, 3), destination.savedBytes)
    }

    @Test fun mapsRendererExceptionWithoutCallingPlatform() = runBlocking {
        val destination = RecordingDestination()
        val result = PaletteExportCoordinator(ThrowingRenderer(), destination).share(content("Palette 1"))
        assertEquals(PaletteExportResult.RenderFailed, result)
        assertEquals(0, destination.calls)
    }
}
```

- [ ] **Step 2: Run the coordinator test and confirm it fails**

Run: `./gradlew :shared:testAndroidHostTest --tests '*PaletteExportCoordinatorTest'`

Expected: FAIL because coordinator and platform boundary are missing.

- [ ] **Step 3: Implement the boundary and coordinator**

```kotlin
interface PaletteImageDestination {
    suspend fun save(filename: String, png: ByteArray): PaletteExportResult
    suspend fun share(filename: String, png: ByteArray): PaletteExportResult
}

@Composable
expect fun rememberPaletteImageDestination(): PaletteImageDestination

class PaletteExportCoordinator(
    private val renderer: PalettePngRenderer,
    private val destination: PaletteImageDestination,
) {
    suspend fun save(content: PaletteExportContent) = execute(content, destination::save)
    suspend fun share(content: PaletteExportContent) = execute(content, destination::share)
}
```

Define `fun interface PalettePngRenderer { suspend fun render(content: PaletteExportContent): ByteArray }` and make `PaletteImageRenderer` implement it. `execute` catches renderer exceptions as `RenderFailed`, calculates the filename once, and catches adapter exceptions as `PlatformFailed`.

- [ ] **Step 4: Run all common export tests**

Run: `./gradlew :shared:testAndroidHostTest --tests '*PaletteExport*Test' --tests '*PaletteImageRendererTest'`

Expected: PASS.

- [ ] **Step 5: Commit coordination logic**

```bash
git add shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/platform/PaletteImageDestination.kt shared/src/commonTest/kotlin/com/jesstoselli/ohuhuconverter/feature/export
git commit -m "feat: coordinate palette image exports"
```

---

### Task 4: Android Gallery and native sharing adapter

**Files:**
- Create: `shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidPaletteImageDestination.kt`
- Modify: `shared/build.gradle.kts`
- Modify: `androidApp/src/main/AndroidManifest.xml`
- Create: `androidApp/src/main/res/xml/share_paths.xml`

**Interfaces:**
- Consumes: common `PaletteImageDestination` and `PaletteExportResult`.
- Produces: Android `actual rememberPaletteImageDestination()`.

- [ ] **Step 1: Add Android file-sharing configuration**

Declare `android.permission.WRITE_EXTERNAL_STORAGE` with `android:maxSdkVersion="28"`. Register `androidx.core.content.FileProvider` with authority `${applicationId}.fileprovider`, `grantUriPermissions="true"`, `exported="false"`, and `@xml/share_paths`. The paths file exposes only `<cache-path name="palette_exports" path="palette_exports/" />`.

- [ ] **Step 2: Implement Gallery saving**

For API 29+, insert into `MediaStore.Images.Media.EXTERNAL_CONTENT_URI` with `DISPLAY_NAME`, `MIME_TYPE=image/png`, `RELATIVE_PATH=Pictures/Ohuhu Converter`, and pending-state protection. For API 26–28, request `WRITE_EXTERNAL_STORAGE` through `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`, then insert/write through MediaStore. Return `PermissionDenied` when the request is denied and delete an inserted row if writing fails.

- [ ] **Step 3: Implement sharing**

Delete the previous contents of `context.cacheDir/palette_exports`, recreate the directory, write bytes to `<filename>`, obtain a content URI through `FileProvider.getUriForFile`, and launch:

```kotlin
Intent.createChooser(
    Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    },
    null,
).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
```

Return `SharePresented` after the chooser starts and `PlatformFailed` when no activity can handle it or file/URI creation fails.

- [ ] **Step 4: Compile Android and inspect the merged manifest**

Run: `./gradlew :shared:compileAndroidMain :androidApp:processDebugMainManifest :androidApp:assembleDebug`

Expected: BUILD SUCCESSFUL; the merged manifest contains the permission capped at API 28 and the non-exported FileProvider.

- [ ] **Step 5: Commit the Android adapter**

```bash
git add shared/build.gradle.kts shared/src/androidMain/kotlin/com/jesstoselli/ohuhuconverter/platform/AndroidPaletteImageDestination.kt androidApp/src/main/AndroidManifest.xml androidApp/src/main/res/xml/share_paths.xml
git commit -m "feat: export palette images on Android"
```

---

### Task 5: iOS Photos and native sharing adapter

**Files:**
- Create: `shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosPaletteImageDestination.kt`
- Modify: `iosApp/iosApp/Info.plist`

**Interfaces:**
- Consumes: common `PaletteImageDestination` and `PaletteExportResult`.
- Produces: iOS `actual rememberPaletteImageDestination()`.

- [ ] **Step 1: Declare the Photos usage reason**

Add `NSPhotoLibraryAddUsageDescription` with an English system-dialog message: `Save exported marker palettes to your photo library.` The in-app labels remain localized through Compose resources.

- [ ] **Step 2: Implement Photos saving**

Convert PNG bytes to `NSData`, request `.addOnly` authorization with `PHPhotoLibrary.requestAuthorizationForAccessLevel`, and map denied/restricted to `PermissionDenied`. For authorized/limited access, call `performChanges` and create the asset with `PHAssetCreationRequest.creationRequestForAsset().addResourceWithType(PHAssetResourceTypePhoto, data, null)`. Resume the suspended operation with `Saved` only when the completion callback reports success.

- [ ] **Step 3: Implement native sharing**

Delete the previous `NSTemporaryDirectory()/ohuhu-palette-exports` directory, recreate it, write the PNG atomically as `<filename>`, resolve the foreground key window's topmost view controller, and present `UIActivityViewController(listOf(fileUrl), null)`. Configure `popoverPresentationController.sourceView` and `sourceRect` for iPad before presentation. Return `SharePresented` after successful presentation; return `PlatformFailed` if the data, file URL, or presenter cannot be created.

- [ ] **Step 4: Compile the iOS simulator target**

Run: `./gradlew :shared:compileKotlinIosSimulatorArm64`

Expected: BUILD SUCCESSFUL with Photos/UIKit interop signatures resolved.

- [ ] **Step 5: Commit the iOS adapter**

```bash
git add shared/src/iosMain/kotlin/com/jesstoselli/ohuhuconverter/platform/IosPaletteImageDestination.kt iosApp/iosApp/Info.plist
git commit -m "feat: export palette images on iOS"
```

---

### Task 6: Shared export bottom sheet and screen integration

**Files:**
- Create: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteExportSheet.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoriteDetailScreen.kt`
- Modify: `shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt`
- Modify: `shared/src/commonMain/composeResources/values/strings.xml`
- Modify: `shared/src/commonMain/composeResources/values-pt/strings.xml`

**Interfaces:**
- Consumes: `PaletteExportCoordinator`, `PaletteExportContent`, and ordered palette entries.
- Produces: export icons in both approved locations and reusable `PaletteExportSheet`.

- [ ] **Step 1: Add localized copy**

Add English and Portuguese resources for export/share accessibility, `Save image`, `Share image`, `My Ohuhu Palette`, the digital-versus-paper disclaimer, working state, saved confirmation, permission denial, rendering failure, and platform failure.

- [ ] **Step 2: Implement the reusable modal bottom sheet**

`PaletteExportSheet` receives `visible`, `workingAction`, `onDismiss`, `onSave`, and `onShare`. Use `ModalBottomSheet`, two full-width action rows with icons and labels, and a progress indicator only on the running action. Disable dismissal and repeated actions while work is active.

- [ ] **Step 3: Add the export action to the palette in progress**

Extend `PaletteScreen` with `onSaveImage: suspend (PaletteExportContent) -> PaletteExportResult` and `onShareImage`. Show the export icon only when `state.slots.isNotEmpty()`. Build content with localized `My Ohuhu Palette`, disclaimer, and `state.slots.map { it.entry.toExportColor() }`. Launch operations in a remembered coroutine scope, show result through the existing snackbar host, and close the sheet on success.

- [ ] **Step 4: Add the export action to favorite detail**

Extend `FavoriteDetailScreen` with the same two suspend callbacks. Place the export icon beside edit-name, show it only when `entries.isNotEmpty()`, and build content from `favorite.displayName()`, the localized disclaimer, and ordered `entries`. Use the shared sheet and the same result-to-message mapping.

- [ ] **Step 5: Wire the coordinator once in `ReadyApp`**

Create and remember the platform destination, renderer, and coordinator:

```kotlin
val imageDestination = rememberPaletteImageDestination()
val exportCoordinator = remember(imageDestination) {
    PaletteExportCoordinator(PaletteImageRenderer(), imageDestination)
}
```

Pass `exportCoordinator::save` and `exportCoordinator::share` to both screens. Do not store PNG bytes or export state in `PaletteStateHolder` or `FavoritesStateHolder`.

- [ ] **Step 6: Compile and run common tests**

Run: `./gradlew :shared:testAndroidHostTest :shared:compileKotlinIosSimulatorArm64`

Expected: BUILD SUCCESSFUL and all common tests pass.

- [ ] **Step 7: Commit the UI integration**

```bash
git add shared/src/commonMain/composeResources shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/App.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/export/PaletteExportSheet.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/palette/PaletteScreen.kt shared/src/commonMain/kotlin/com/jesstoselli/ohuhuconverter/feature/favorites/FavoriteDetailScreen.kt
git commit -m "feat: share and save palette images"
```

---

### Task 7: Roadmap, complete verification, and device checks

**Files:**
- Modify: `ROADMAP.md`

**Interfaces:**
- Consumes: completed Tasks 1–6.
- Produces: verified Android/iOS feature and updated roadmap status.

- [ ] **Step 1: Mark export and sharing complete in the roadmap**

Move the export/share section above future priorities and record PNG generation, native gallery saving, native sharing, favorite support, in-progress support, localization, and offline operation as completed.

- [ ] **Step 2: Run the complete automated suite**

Run: `python3 -m unittest discover -s tools/catalog/tests -v`

Expected: all catalog tests PASS.

Run: `./gradlew :shared:allTests :androidApp:assembleDebug`

Expected: BUILD SUCCESSFUL for Android host tests, iOS simulator tests, and debug APK assembly.

- [ ] **Step 3: Perform the manual acceptance matrix**

On Android and iOS, verify:

- one-, two-, five-, and eight-color images are 1080×1350 and visually readable;
- in-progress export uses the localized default title;
- favorite export uses its custom or automatic display name;
- color strip and marker grid preserve order;
- Save places the PNG in Gallery/Photos;
- Share opens the native chooser/share sheet with a readable PNG;
- denied Photos/storage permission shows localized feedback and changes no palette data;
- English and Portuguese labels and exported disclaimers are correct;
- repeated taps cannot start concurrent exports;
- empty palettes expose no export action.

- [ ] **Step 4: Commit roadmap completion**

```bash
git add ROADMAP.md
git commit -m "docs: mark palette export complete"
```
