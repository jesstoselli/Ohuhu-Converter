package com.jesstoselli.ohuhuconverter.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoImage
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceKind
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceResult
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberPhotoSource(
    onResult: (PhotoSourceResult) -> Unit,
): PhotoSource {
    val context = LocalContext.current.applicationContext
    val latestResult by rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    var capture by remember { mutableStateOf<CaptureTarget?>(null) }

    fun decode(uri: Uri, cleanup: File? = null) {
        scope.launch {
            val result = withContext(Dispatchers.Default) {
                try {
                    decodePhoto(context, uri)?.let(PhotoSourceResult::Selected)
                        ?: PhotoSourceResult.Failed
                } catch (_: Throwable) {
                    PhotoSourceResult.Failed
                } finally {
                    cleanup?.delete()
                }
            }
            latestResult(result)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) latestResult(PhotoSourceResult.Cancelled) else decode(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val target = capture
        capture = null
        when {
            target == null -> latestResult(PhotoSourceResult.Failed)
            success -> decode(target.uri, target.file)
            else -> {
                target.file.delete()
                latestResult(PhotoSourceResult.Cancelled)
            }
        }
    }

    return remember(context, galleryLauncher, cameraLauncher) {
        object : PhotoSource {
            override fun launch(kind: PhotoSourceKind) {
                when (kind) {
                    PhotoSourceKind.Gallery -> galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                    PhotoSourceKind.Camera -> {
                        val directory = File(context.cacheDir, "photo_capture").apply { mkdirs() }
                        val file = File(directory, "capture.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        capture = CaptureTarget(file, uri)
                        try {
                            cameraLauncher.launch(uri)
                        } catch (_: ActivityNotFoundException) {
                            capture = null
                            file.delete()
                            latestResult(PhotoSourceResult.Unavailable)
                        } catch (_: Throwable) {
                            capture = null
                            file.delete()
                            latestResult(PhotoSourceResult.Failed)
                        }
                    }
                }
            }
        }
    }
}

private data class CaptureTarget(val file: File, val uri: Uri)

private fun decodePhoto(context: Context, uri: Uri): PhotoImage? {
    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longestEdge = maxOf(info.size.width, info.size.height)
            if (longestEdge > PREVIEW_MAX_EDGE) {
                decoder.setTargetSampleSize(sampleSize(longestEdge, PREVIEW_MAX_EDGE))
            }
        }
    } else {
        decodeLegacy(context, uri)?.normalizedForExif(context, uri)
    } ?: return null

    val preview = decoded.scaledLongestEdge(PREVIEW_MAX_EDGE)
    val analysis = preview.scaledLongestEdge(ANALYSIS_MAX_EDGE)
    return try {
        val encoded = ByteArrayOutputStream().use { output ->
            if (!preview.compress(Bitmap.CompressFormat.JPEG, 90, output)) return null
            output.toByteArray()
        }
        val pixels = IntArray(analysis.width * analysis.height)
        analysis.getPixels(pixels, 0, analysis.width, 0, 0, analysis.width, analysis.height)
        PhotoImage(encoded, preview.width, preview.height, pixels)
    } finally {
        if (analysis !== preview) analysis.recycle()
        if (preview !== decoded) preview.recycle()
        if (!decoded.isRecycled) decoded.recycle()
    }
}

private fun decodeLegacy(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize(maxOf(bounds.outWidth, bounds.outHeight), PREVIEW_MAX_EDGE)
    }
    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
}

private fun Bitmap.normalizedForExif(context: Context, uri: Uri): Bitmap {
    val orientation = context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    } ?: ExifInterface.ORIENTATION_NORMAL
    val matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setRotate(180f).also { postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSPOSE -> setRotate(90f).also { postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> setRotate(-90f).also { postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
        }
    }
    if (matrix.isIdentity) return this
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true).also {
        if (it !== this) recycle()
    }
}

private fun Bitmap.scaledLongestEdge(maxEdge: Int): Bitmap {
    val longestEdge = maxOf(width, height)
    if (longestEdge <= maxEdge) return this
    val scale = maxEdge.toFloat() / longestEdge
    return Bitmap.createScaledBitmap(
        this,
        (width * scale).toInt().coerceAtLeast(1),
        (height * scale).toInt().coerceAtLeast(1),
        true,
    )
}

private fun sampleSize(longestEdge: Int, targetEdge: Int): Int {
    var sample = 1
    while (longestEdge / (sample * 2) >= targetEdge) sample *= 2
    return sample
}

private const val PREVIEW_MAX_EDGE = 1024
private const val ANALYSIS_MAX_EDGE = 256
