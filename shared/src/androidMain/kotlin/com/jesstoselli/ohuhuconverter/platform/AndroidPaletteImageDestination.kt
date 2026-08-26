package com.jesstoselli.ohuhuconverter.platform

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportResult
import com.jesstoselli.ohuhuconverter.feature.export.PaletteRenderedImage
import com.jesstoselli.ohuhuconverter.feature.export.requireImageBitmap
import kotlinx.coroutines.CompletableDeferred
import java.io.File

private class AndroidPaletteImageDestination(
    private val context: Context,
    private val requestLegacyPermission: suspend () -> Boolean,
) : PaletteImageDestination {
    override suspend fun save(filename: String, image: PaletteRenderedImage): PaletteExportResult {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && !requestLegacyPermission()) {
            return PaletteExportResult.PermissionDenied
        }

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Ohuhu Converter")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return PaletteExportResult.PlatformFailed

        return try {
            resolver.openOutputStream(uri)?.use { stream ->
                check(image.requireImageBitmap().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream))
            } ?: error("Unable to open gallery output")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(uri, ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }, null, null)
            }
            PaletteExportResult.Saved
        } catch (_: Throwable) {
            resolver.delete(uri, null, null)
            PaletteExportResult.PlatformFailed
        }
    }

    override suspend fun share(filename: String, image: PaletteRenderedImage): PaletteExportResult {
        return try {
            val directory = File(context.cacheDir, "palette_exports").apply { mkdirs() }
            directory.listFiles()?.forEach(File::delete)
            val file = File(directory, filename)
            file.outputStream().use { stream ->
                check(image.requireImageBitmap().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            PaletteExportResult.SharePresented
        } catch (_: Throwable) {
            PaletteExportResult.PlatformFailed
        }
    }
}

@Composable
actual fun rememberPaletteImageDestination(): PaletteImageDestination {
    val context = LocalContext.current.applicationContext
    var pendingPermission by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingPermission?.complete(granted)
        pendingPermission = null
    }
    return remember(context, launcher) {
        AndroidPaletteImageDestination(context) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                true
            } else {
                CompletableDeferred<Boolean>().also {
                    pendingPermission = it
                    launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }.await()
            }
        }
    }
}
