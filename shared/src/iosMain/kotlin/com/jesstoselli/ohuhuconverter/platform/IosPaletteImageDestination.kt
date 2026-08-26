package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asSkiaBitmap
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportResult
import com.jesstoselli.ohuhuconverter.feature.export.PaletteRenderedImage
import com.jesstoselli.ohuhuconverter.feature.export.requireImageBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.Photos.PHAssetChangeRequest
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosPaletteImageDestination : PaletteImageDestination {
    override suspend fun save(filename: String, image: PaletteRenderedImage): PaletteExportResult {
        val uiImage = image.toUIImage() ?: return PaletteExportResult.RenderFailed
        val status = suspendCoroutine { continuation ->
            PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) {
                continuation.resume(it)
            }
        }
        if (status != PHAuthorizationStatusAuthorized && status != PHAuthorizationStatusLimited) {
            return PaletteExportResult.PermissionDenied
        }
        val saved = suspendCoroutine { continuation ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                changeBlock = { PHAssetChangeRequest.creationRequestForAssetFromImage(uiImage) },
                completionHandler = { success, _ -> continuation.resume(success) },
            )
        }
        return if (saved) PaletteExportResult.Saved else PaletteExportResult.PlatformFailed
    }

    override suspend fun share(filename: String, image: PaletteRenderedImage): PaletteExportResult {
        val data = image.toNSData() ?: return PaletteExportResult.RenderFailed
        val path = NSTemporaryDirectory() + filename
        if (!data.writeToFile(path, atomically = true)) return PaletteExportResult.PlatformFailed
        val url = NSURL.fileURLWithPath(path)
        val controller = UIActivityViewController(listOf(url), null)
        val presenter = UIApplication.sharedApplication.keyWindow?.rootViewController?.topPresenter()
            ?: return PaletteExportResult.PlatformFailed
        controller.popoverPresentationController?.sourceView = presenter.view
        presenter.presentViewController(controller, animated = true, completion = null)
        return PaletteExportResult.SharePresented
    }

    private fun UIViewController.topPresenter(): UIViewController =
        presentedViewController?.topPresenter() ?: this

    private fun PaletteRenderedImage.toUIImage(): UIImage? = toNSData()?.let(::UIImage)

    private fun PaletteRenderedImage.toNSData(): NSData? {
        val bytes = Image.makeFromBitmap(requireImageBitmap().asSkiaBitmap())
            .encodeToData()
            ?.bytes
            ?: return null
        return bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
    }
}

@Composable
actual fun rememberPaletteImageDestination(): PaletteImageDestination = remember {
    IosPaletteImageDestination()
}
