package com.jesstoselli.ohuhuconverter.feature.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.parseHexColor
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportContent
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportCoordinator
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportIconButton
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportResult
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportSheet
import com.jesstoselli.ohuhuconverter.feature.export.toExportColor
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteEntry
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.back_action
import ohuhuconverter.shared.generated.resources.cancel_action
import ohuhuconverter.shared.generated.resources.delete_action
import ohuhuconverter.shared.generated.resources.delete_palette
import ohuhuconverter.shared.generated.resources.delete_palette_body
import ohuhuconverter.shared.generated.resources.delete_palette_title
import ohuhuconverter.shared.generated.resources.edit_name
import ohuhuconverter.shared.generated.resources.favorite_color_count
import ohuhuconverter.shared.generated.resources.palette_name_optional
import ohuhuconverter.shared.generated.resources.palette_export_disclaimer
import ohuhuconverter.shared.generated.resources.palette_export_failed
import ohuhuconverter.shared.generated.resources.palette_image_saved
import ohuhuconverter.shared.generated.resources.palette_photo_permission_denied
import ohuhuconverter.shared.generated.resources.palette_share_opened
import ohuhuconverter.shared.generated.resources.rename_palette_title
import ohuhuconverter.shared.generated.resources.save_changes
import ohuhuconverter.shared.generated.resources.use_in_palette
import org.jetbrains.compose.resources.stringResource

@Composable
fun FavoriteDetailScreen(
    favorite: FavoritePalette,
    entries: List<PaletteEntry>,
    exportCoordinator: PaletteExportCoordinator,
    onBack: () -> Unit,
    onUse: () -> Unit,
    onRename: (String?) -> Boolean,
    onDelete: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    var deleteDialogOpen by remember { mutableStateOf(false) }
    var renameDialogOpen by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf("") }
    var exportSheetOpen by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<PaletteExportResult?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val exportDisclaimer = stringResource(Res.string.palette_export_disclaimer)
    val exportFeedback = exportResult?.feedbackText()
    LaunchedEffect(exportResult) {
        exportFeedback?.let { snackbarHostState.showSnackbar(it) }
        exportResult = null
    }
    Box(modifier = modifier.fillMaxSize()) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                TextButton(onClick = onBack) {
                    Text("←  ${stringResource(Res.string.back_action)}")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        favorite.displayName(),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PaletteExportIconButton(onClick = { exportSheetOpen = true })
                        TextButton(
                            onClick = {
                                editedName = favorite.customName.orEmpty()
                                renameDialogOpen = true
                            },
                        ) {
                            Text(stringResource(Res.string.edit_name))
                        }
                    }
                }
                Text(
                    stringResource(Res.string.favorite_color_count, entries.size),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp)) {
                FavoriteColorStrip(entries, Modifier.fillMaxWidth().height(150.dp))
            }
        }
        item {
            Button(
                onClick = onUse,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(Res.string.use_in_palette))
            }
        }
        items(entries, key = { it.marker.id }) { entry ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(width = 28.dp, height = 58.dp)
                            .background(
                                parseHexColor(entry.color.hex) ?: MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(5.dp),
                            ),
                    )
                    Column {
                        Text(entry.marker.code, style = MaterialTheme.typography.titleLarge)
                        Text(
                            entry.marker.name ?: entry.marker.code,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            TextButton(
                onClick = { deleteDialogOpen = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.delete_palette), color = MaterialTheme.colorScheme.error)
            }
        }
        item { Box(Modifier.height(20.dp)) }
      }
      SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
      )
    }

    if (deleteDialogOpen) {
        AlertDialog(
            onDismissRequest = { deleteDialogOpen = false },
            title = { Text(stringResource(Res.string.delete_palette_title)) },
            text = { Text(stringResource(Res.string.delete_palette_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onDelete()) {
                            deleteDialogOpen = false
                            onBack()
                        }
                    },
                ) {
                    Text(stringResource(Res.string.delete_action), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialogOpen = false }) {
                    Text(stringResource(Res.string.cancel_action))
                }
            },
        )
    }

    if (renameDialogOpen) {
        AlertDialog(
            onDismissRequest = { renameDialogOpen = false },
            title = { Text(stringResource(Res.string.rename_palette_title)) },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text(stringResource(Res.string.palette_name_optional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onRename(editedName)) renameDialogOpen = false
                    },
                ) {
                    Text(stringResource(Res.string.save_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogOpen = false }) {
                    Text(stringResource(Res.string.cancel_action))
                }
            },
        )
    }
    if (exportSheetOpen && entries.isNotEmpty()) {
        PaletteExportSheet(
            content = PaletteExportContent(
                title = favorite.displayName(),
                disclaimer = exportDisclaimer,
                colors = entries.map(PaletteEntry::toExportColor),
            ),
            coordinator = exportCoordinator,
            onDismiss = { exportSheetOpen = false },
            onResult = { exportResult = it },
        )
    }
}

@Composable
private fun PaletteExportResult.feedbackText(): String = when (this) {
    PaletteExportResult.Saved -> stringResource(Res.string.palette_image_saved)
    PaletteExportResult.SharePresented -> stringResource(Res.string.palette_share_opened)
    PaletteExportResult.PermissionDenied -> stringResource(Res.string.palette_photo_permission_denied)
    PaletteExportResult.RenderFailed, PaletteExportResult.PlatformFailed ->
        stringResource(Res.string.palette_export_failed)
}
