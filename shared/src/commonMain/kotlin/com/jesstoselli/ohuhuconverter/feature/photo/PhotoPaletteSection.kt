package com.jesstoselli.ohuhuconverter.feature.photo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.MarkerCode
import com.jesstoselli.ohuhuconverter.designsystem.parseHexColor
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.nearest_disclaimer
import ohuhuconverter.shared.generated.resources.photo_analyzing
import ohuhuconverter.shared.generated.resources.photo_camera_action
import ohuhuconverter.shared.generated.resources.photo_camera_unavailable
import ohuhuconverter.shared.generated.resources.photo_colors_title
import ohuhuconverter.shared.generated.resources.photo_comparison_hint
import ohuhuconverter.shared.generated.resources.photo_gallery_action
import ohuhuconverter.shared.generated.resources.photo_invalid
import ohuhuconverter.shared.generated.resources.photo_permission_denied
import ohuhuconverter.shared.generated.resources.photo_remove_action
import ohuhuconverter.shared.generated.resources.photo_replace_action
import ohuhuconverter.shared.generated.resources.photo_source_title
import ohuhuconverter.shared.generated.resources.photo_use_action
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun PhotoPaletteSection(
    state: PhotoPaletteUiState,
    onSourceSelected: (PhotoSourceKind) -> Unit,
    onRemovePhoto: () -> Unit,
    onMarkerSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sourceSheetOpen by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val preview = remember(state.encodedPreview) {
            state.encodedPreview?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
        }
        if (preview == null) {
            OutlinedButton(
                onClick = { sourceSheetOpen = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(stringResource(Res.string.photo_use_action))
            }
        } else {
            Image(
                bitmap = preview,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { sourceSheetOpen = true }) {
                    Text(stringResource(Res.string.photo_replace_action))
                }
                TextButton(onClick = onRemovePhoto) {
                    Text(stringResource(Res.string.photo_remove_action))
                }
            }
        }

        if (state.isAnalyzing) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(
                stringResource(Res.string.photo_analyzing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.message?.let { message ->
            Text(
                text = stringResource(message.resource()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (state.matches.isNotEmpty()) {
            Text(
                stringResource(Res.string.photo_colors_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(Res.string.photo_comparison_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.matches, key = { it.marker.currentMarker.id }) { match ->
                    PhotoMatchCard(match) {
                        onMarkerSelected(match.marker.currentMarker.id)
                    }
                }
            }
            Text(
                stringResource(Res.string.nearest_disclaimer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (sourceSheetOpen) {
        ModalBottomSheet(onDismissRequest = { sourceSheetOpen = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(Res.string.photo_source_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                PhotoSourceAction(stringResource(Res.string.photo_gallery_action)) {
                    sourceSheetOpen = false
                    onSourceSelected(PhotoSourceKind.Gallery)
                }
                PhotoSourceAction(stringResource(Res.string.photo_camera_action)) {
                    sourceSheetOpen = false
                    onSourceSelected(PhotoSourceKind.Camera)
                }
                Box(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun PhotoSourceAction(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp))
    }
}

@Composable
private fun PhotoMatchCard(match: PhotoPaletteMatch, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(136.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                Box(
                    Modifier.weight(1f).height(176.dp).background(
                        parseHexColor(match.sourceColor.hex) ?: MaterialTheme.colorScheme.outline,
                    ),
                )
                Box(
                    Modifier.weight(1f).height(176.dp).background(
                        parseHexColor(match.marker.color.hex) ?: MaterialTheme.colorScheme.outline,
                    ),
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                MarkerCode(match.marker.currentMarker.code)
                Text(
                    match.marker.currentMarker.name ?: match.marker.currentMarker.code,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun PhotoPaletteMessage.resource() = when (this) {
    PhotoPaletteMessage.PermissionDenied -> Res.string.photo_permission_denied
    PhotoPaletteMessage.CameraUnavailable -> Res.string.photo_camera_unavailable
    PhotoPaletteMessage.InvalidImage -> Res.string.photo_invalid
}
