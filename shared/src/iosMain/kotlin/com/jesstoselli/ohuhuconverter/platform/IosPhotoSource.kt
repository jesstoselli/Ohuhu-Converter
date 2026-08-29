package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoImage
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceKind
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceResult
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import org.jetbrains.skia.SamplingMode
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIViewController
import platform.UIKit.drawInRect
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosPhotoSource(
    onResult: (PhotoSourceResult) -> Unit,
) : PhotoSource {
    private val coordinator = IosPhotoPickerCoordinator(onResult)

    override fun launch(kind: PhotoSourceKind) = coordinator.launch(kind)

    fun close() = coordinator.close()
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosPhotoPickerCoordinator(
    private val onResult: (PhotoSourceResult) -> Unit,
) : NSObject(),
    PHPickerViewControllerDelegateProtocol,
    UIImagePickerControllerDelegateProtocol,
    UINavigationControllerDelegateProtocol {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun launch(kind: PhotoSourceKind) {
        when (kind) {
            PhotoSourceKind.Gallery -> presentGallery()
            PhotoSourceKind.Camera -> presentCamera()
        }
    }

    fun close() {
        scope.cancel()
    }

    private fun presentGallery() {
        val presenter = presenter() ?: return onResult(PhotoSourceResult.Unavailable)
        val configuration = PHPickerConfiguration().apply {
            selectionLimit = 1
            filter = PHPickerFilter.imagesFilter
        }
        val picker = PHPickerViewController(configuration).apply {
            delegate = this@IosPhotoPickerCoordinator
        }
        presenter.presentViewController(picker, animated = true, completion = null)
    }

    private fun presentCamera() {
        if (!UIImagePickerController.isSourceTypeAvailable(
                UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera,
            )
        ) {
            onResult(PhotoSourceResult.Unavailable)
            return
        }
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> showCameraPicker()
            AVAuthorizationStatusNotDetermined -> AVCaptureDevice.requestAccessForMediaType(
                AVMediaTypeVideo,
            ) { granted ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (granted) showCameraPicker() else onResult(PhotoSourceResult.PermissionDenied)
                }
            }
            AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted ->
                onResult(PhotoSourceResult.PermissionDenied)
            else -> onResult(PhotoSourceResult.PermissionDenied)
        }
    }

    private fun showCameraPicker() {
        val presenter = presenter() ?: return onResult(PhotoSourceResult.Unavailable)
        val picker = UIImagePickerController().apply {
            sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
            mediaTypes = listOf(UTTypeImage.identifier)
            delegate = this@IosPhotoPickerCoordinator
        }
        presenter.presentViewController(picker, animated = true, completion = null)
    }

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
            ?: return onResult(PhotoSourceResult.Cancelled)
        result.itemProvider.loadDataRepresentationForTypeIdentifier(UTTypeImage.identifier) { data, _ ->
            val image = data?.let(::UIImage)
            if (image == null) {
                dispatchResult(PhotoSourceResult.Failed)
            } else {
                process(image)
            }
        }
    }

    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>,
    ) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        if (image == null) dispatchResult(PhotoSourceResult.Failed) else process(image)
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        onResult(PhotoSourceResult.Cancelled)
    }

    private fun process(image: UIImage) {
        scope.launch {
            val result = runCatching { image.toPhotoImage() }
                .getOrNull()
                ?.let(PhotoSourceResult::Selected)
                ?: PhotoSourceResult.Failed
            withContext(Dispatchers.Main) { onResult(result) }
        }
    }

    private fun dispatchResult(result: PhotoSourceResult) {
        dispatch_async(dispatch_get_main_queue()) { onResult(result) }
    }

    private fun presenter(): UIViewController? =
        UIApplication.sharedApplication.keyWindow?.rootViewController?.topPresenter()

    private fun UIViewController.topPresenter(): UIViewController =
        presentedViewController?.topPresenter() ?: this
}

@Composable
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun rememberPhotoSource(
    onResult: (PhotoSourceResult) -> Unit,
): PhotoSource {
    val latestResult = rememberUpdatedState(onResult)
    val source = remember { IosPhotoSource { latestResult.value(it) } }
    DisposableEffect(source) {
        onDispose(source::close)
    }
    return source
}

@OptIn(ExperimentalForeignApi::class)
private fun UIImage.toPhotoImage(): PhotoImage? {
    val originalWidth = size.useContents { width }
    val originalHeight = size.useContents { height }
    if (originalWidth <= 0.0 || originalHeight <= 0.0) return null
    val scale = minOf(1.0, PREVIEW_MAX_EDGE / maxOf(originalWidth, originalHeight))
    val width = (originalWidth * scale).toInt().coerceAtLeast(1)
    val height = (originalHeight * scale).toInt().coerceAtLeast(1)
    val normalized = renderUpright(width, height) ?: return null
    val encoded = UIImageJPEGRepresentation(normalized, 0.9)?.toByteArray() ?: return null
    val pixels = encoded.analysisPixels() ?: return null
    return PhotoImage(encoded, width, height, pixels)
}

@OptIn(ExperimentalForeignApi::class)
private fun UIImage.renderUpright(width: Int, height: Int): UIImage? {
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(width.toDouble(), height.toDouble()), false, 1.0)
    return try {
        drawInRect(CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()))
        UIGraphicsGetImageFromCurrentImageContext()
    } finally {
        UIGraphicsEndImageContext()
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray? =
    bytes?.reinterpret<ByteVar>()?.readBytes(length.toInt())

private fun ByteArray.analysisPixels(): IntArray? {
    val image = Image.makeFromEncoded(this)
    val scale = minOf(1f, ANALYSIS_MAX_EDGE.toFloat() / maxOf(image.width, image.height))
    val width = (image.width * scale).toInt().coerceAtLeast(1)
    val height = (image.height * scale).toInt().coerceAtLeast(1)
    val bitmap = Bitmap()
    return try {
        if (!bitmap.allocN32Pixels(width, height)) return null
        val pixels = bitmap.peekPixels() ?: return null
        if (!image.scalePixels(pixels, SamplingMode.LINEAR, false)) return null
        IntArray(width * height) { index -> bitmap.getColor(index % width, index / width) }
    } finally {
        bitmap.close()
        image.close()
    }
}

private const val PREVIEW_MAX_EDGE = 1024.0
private const val ANALYSIS_MAX_EDGE = 256
