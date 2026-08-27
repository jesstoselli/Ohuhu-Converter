package com.jesstoselli.ohuhuconverter.feature.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.parseHexColor
import com.jesstoselli.ohuhuconverter.domain.MarkerSet
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportContent
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportCoordinator
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportIconButton
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportResult
import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportSheet
import com.jesstoselli.ohuhuconverter.feature.export.toExportColor
import com.jesstoselli.ohuhuconverter.feature.favorites.FavoritesMessage
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.all_colors
import ohuhuconverter.shared.generated.resources.all_sets
import ohuhuconverter.shared.generated.resources.cancel_action
import ohuhuconverter.shared.generated.resources.clear_palette
import ohuhuconverter.shared.generated.resources.collection_only
import ohuhuconverter.shared.generated.resources.generate_palette
import ohuhuconverter.shared.generated.resources.harmony_analogous
import ohuhuconverter.shared.generated.resources.harmony_complementary
import ohuhuconverter.shared.generated.resources.harmony_monochromatic
import ohuhuconverter.shared.generated.resources.harmony_random
import ohuhuconverter.shared.generated.resources.harmony_too_many_locked
import ohuhuconverter.shared.generated.resources.favorite_duplicate
import ohuhuconverter.shared.generated.resources.favorite_too_few
import ohuhuconverter.shared.generated.resources.favorite_saved
import ohuhuconverter.shared.generated.resources.favorites_storage_error
import ohuhuconverter.shared.generated.resources.lock_color
import ohuhuconverter.shared.generated.resources.palette_empty
import ohuhuconverter.shared.generated.resources.palette_full
import ohuhuconverter.shared.generated.resources.palette_export_default_title
import ohuhuconverter.shared.generated.resources.palette_export_disclaimer
import ohuhuconverter.shared.generated.resources.palette_export_failed
import ohuhuconverter.shared.generated.resources.palette_image_saved
import ohuhuconverter.shared.generated.resources.palette_photo_permission_denied
import ohuhuconverter.shared.generated.resources.palette_share_opened
import ohuhuconverter.shared.generated.resources.palette_duplicate_color
import ohuhuconverter.shared.generated.resources.palette_storage_error
import ohuhuconverter.shared.generated.resources.palette_intro
import ohuhuconverter.shared.generated.resources.palette_harmony
import ohuhuconverter.shared.generated.resources.palette_not_enough
import ohuhuconverter.shared.generated.resources.palette_name_hint
import ohuhuconverter.shared.generated.resources.palette_name_optional
import ohuhuconverter.shared.generated.resources.palette_set
import ohuhuconverter.shared.generated.resources.palette_size
import ohuhuconverter.shared.generated.resources.palette_style
import ohuhuconverter.shared.generated.resources.palette_title
import ohuhuconverter.shared.generated.resources.save_palette
import ohuhuconverter.shared.generated.resources.save_palette_title
import ohuhuconverter.shared.generated.resources.remove_color
import ohuhuconverter.shared.generated.resources.style_blue
import ohuhuconverter.shared.generated.resources.style_cold
import ohuhuconverter.shared.generated.resources.style_fall
import ohuhuconverter.shared.generated.resources.style_green
import ohuhuconverter.shared.generated.resources.style_neon
import ohuhuconverter.shared.generated.resources.style_pastel
import ohuhuconverter.shared.generated.resources.style_purple
import ohuhuconverter.shared.generated.resources.style_red_pink
import ohuhuconverter.shared.generated.resources.style_spring
import ohuhuconverter.shared.generated.resources.style_summer
import ohuhuconverter.shared.generated.resources.style_vintage
import ohuhuconverter.shared.generated.resources.style_warm
import ohuhuconverter.shared.generated.resources.style_winter
import ohuhuconverter.shared.generated.resources.style_yellow_orange
import ohuhuconverter.shared.generated.resources.unlock_color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PaletteScreen(
    holder: PaletteStateHolder,
    sets: List<MarkerSet>,
    exportCoordinator: PaletteExportCoordinator,
    automaticFavoriteName: String = "",
    saveMessage: FavoritesMessage? = null,
    onSavePalette: (String?) -> Unit = {},
    onSaveMessageShown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state = holder.state
    val snackbarHostState = remember { SnackbarHostState() }
    var saveDialogOpen by remember { mutableStateOf(false) }
    var exportSheetOpen by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<PaletteExportResult?>(null) }
    val exportTitle = stringResource(Res.string.palette_export_default_title)
    val exportDisclaimer = stringResource(Res.string.palette_export_disclaimer)
    val feedback = when (saveMessage) {
        FavoritesMessage.Saved -> stringResource(Res.string.favorite_saved)
        FavoritesMessage.Duplicate -> stringResource(Res.string.favorite_duplicate)
        FavoritesMessage.StorageError -> stringResource(Res.string.favorites_storage_error)
        FavoritesMessage.TooFewColors -> stringResource(Res.string.favorite_too_few)
        null -> null
    }
    val paletteFeedback = when (state.message) {
        PaletteMessage.Duplicate -> stringResource(Res.string.palette_duplicate_color)
        PaletteMessage.Full -> stringResource(Res.string.palette_full)
        PaletteMessage.Missing, PaletteMessage.StorageError -> stringResource(Res.string.palette_storage_error)
        PaletteMessage.TooManyLockedForHarmony -> stringResource(Res.string.harmony_too_many_locked)
        PaletteMessage.NotEnoughColors, null -> null
    }
    LaunchedEffect(saveMessage) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            onSaveMessageShown()
        }
    }
    LaunchedEffect(state.message) {
        if (paletteFeedback != null) {
            snackbarHostState.showSnackbar(paletteFeedback)
            holder.clearMessage()
        }
    }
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
            Column(modifier = Modifier.padding(top = 22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.palette_title), style = MaterialTheme.typography.headlineMedium)
                    if (state.slots.isNotEmpty()) {
                        PaletteExportIconButton(onClick = { exportSheetOpen = true })
                    }
                }
                Text(
                    stringResource(Res.string.palette_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            val styleOptions = PaletteStyle.entries.map { it to stringResource(it.labelResource()) }
            val harmonyOptions = PaletteHarmony.entries.map { it to stringResource(it.labelResource()) }
            val setOptions = listOf(null to stringResource(Res.string.all_sets)) + sets.map { it.id to it.name }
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
                        options = styleOptions,
                        selected = state.settings.style,
                        onSelected = holder::updateStyle,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectionField(
                        modifier = Modifier.weight(1f),
                        label = stringResource(Res.string.palette_harmony),
                        value = stringResource(state.settings.harmony.labelResource()),
                        options = harmonyOptions,
                        selected = state.settings.harmony,
                        onSelected = holder::updateHarmony,
                    )
                    SelectionField(
                        modifier = Modifier.weight(1f),
                        label = stringResource(Res.string.palette_set),
                        value = sets.firstOrNull { it.id == state.settings.setId }?.name
                            ?: stringResource(Res.string.all_sets),
                        options = setOptions,
                        selected = state.settings.setId,
                        onSelected = holder::updateSet,
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.collection_only), style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = state.settings.collectionOnly,
                    onCheckedChange = holder::updateCollectionOnly,
                )
            }
        }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = holder::generate,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("↻  ${stringResource(Res.string.generate_palette)}")
                    }
                    if (state.slots.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { saveDialogOpen = true },
                            enabled = state.slots.size >= 3,
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text("♡  ${stringResource(Res.string.save_palette)}")
                        }
                        TextButton(onClick = holder::clear) {
                            Text(stringResource(Res.string.clear_palette))
                        }
                    }
                }
            }
        if (state.notEnoughColors) {
            item {
                Text(
                    stringResource(Res.string.palette_not_enough),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (state.slots.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(Res.string.palette_empty),
                            modifier = Modifier.padding(28.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.slots.size) { index ->
                        PaletteColorCard(
                            slot = state.slots[index],
                            onToggleLock = { holder.toggleLock(index) },
                            onRemove = { holder.remove(index) },
                        )
                    }
                }
            }
        }
            item { Spacer(Modifier.height(20.dp)) }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
    if (saveDialogOpen) {
        SavePaletteDialog(
            automaticName = automaticFavoriteName,
            onDismiss = { saveDialogOpen = false },
            onSave = { name ->
                onSavePalette(name)
                saveDialogOpen = false
            },
        )
    }
    if (exportSheetOpen && state.slots.isNotEmpty()) {
        PaletteExportSheet(
            content = PaletteExportContent(
                title = exportTitle,
                disclaimer = exportDisclaimer,
                colors = state.slots.map { it.entry.toExportColor() },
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

@Composable
private fun SavePaletteDialog(
    automaticName: String,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.save_palette_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.palette_name_optional)) },
                supportingText = { Text(stringResource(Res.string.palette_name_hint, automaticName)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim().takeIf(String::isNotEmpty)) }) {
                Text(stringResource(Res.string.save_palette))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel_action))
            }
        },
    )
}

@Composable
private fun PaletteColorCard(
    slot: PaletteSlot,
    onToggleLock: () -> Unit,
    onRemove: () -> Unit,
) {
    val swatch = parseHexColor(slot.entry.color.hex) ?: MaterialTheme.colorScheme.outline
    val onSwatch = if (swatch.luminance() > 0.48f) Color(0xFF292622) else Color.White
    val lockLabel = stringResource(if (slot.locked) Res.string.unlock_color else Res.string.lock_color)
    val removeLabel = stringResource(Res.string.remove_color)

    Surface(
        modifier = Modifier.width(132.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(210.dp).background(swatch)) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.18f),
                ) {
                    Text(
                        slot.entry.marker.code,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                TextButton(
                    onClick = onToggleLock,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .semantics { contentDescription = lockLabel },
                ) {
                    LockIcon(locked = slot.locked, color = onSwatch)
                }
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .semantics { contentDescription = removeLabel },
                ) {
                    Text("×", color = onSwatch, style = MaterialTheme.typography.titleLarge)
                }
            }
            Text(
                text = slot.entry.marker.name ?: slot.entry.marker.code,
                modifier = Modifier.padding(12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun LockIcon(
    locked: Boolean,
    color: Color,
) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val stroke = 2.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(4.dp.toPx(), 10.dp.toPx()),
            size = Size(16.dp.toPx(), 11.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Stroke(stroke),
        )
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset((if (locked) 7 else 10).dp.toPx(), 3.dp.toPx()),
            size = Size(10.dp.toPx(), 14.dp.toPx()),
            style = Stroke(stroke),
        )
        if (!locked) {
            drawLine(
                color = color,
                start = Offset(10.dp.toPx(), 10.dp.toPx()),
                end = Offset(10.dp.toPx(), 7.dp.toPx()),
                strokeWidth = stroke,
            )
        }
    }
}

@Composable
private fun <T> SelectionField(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
) {
    var dialogOpen by remember { mutableStateOf(false) }
    Surface(
        onClick = { dialogOpen = true },
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = value,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Text("⌄", style = MaterialTheme.typography.titleLarge)
        }
    }
    if (dialogOpen) {
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = { Text(label) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(options, key = { it.second }) { option ->
                        Surface(
                            onClick = {
                                onSelected(option.first)
                                dialogOpen = false
                            },
                            color = if (option.first == selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(option.second, modifier = Modifier.fillMaxWidth().padding(14.dp))
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

private fun PaletteStyle.labelResource(): StringResource = when (this) {
    PaletteStyle.All -> Res.string.all_colors
    PaletteStyle.Pastel -> Res.string.style_pastel
    PaletteStyle.Cold -> Res.string.style_cold
    PaletteStyle.Warm -> Res.string.style_warm
    PaletteStyle.Summer -> Res.string.style_summer
    PaletteStyle.Spring -> Res.string.style_spring
    PaletteStyle.Winter -> Res.string.style_winter
    PaletteStyle.Fall -> Res.string.style_fall
    PaletteStyle.Vintage -> Res.string.style_vintage
    PaletteStyle.Neon -> Res.string.style_neon
    PaletteStyle.Blue -> Res.string.style_blue
    PaletteStyle.RedPink -> Res.string.style_red_pink
    PaletteStyle.YellowOrange -> Res.string.style_yellow_orange
    PaletteStyle.Green -> Res.string.style_green
    PaletteStyle.Purple -> Res.string.style_purple
}

private fun PaletteHarmony.labelResource(): StringResource = when (this) {
    PaletteHarmony.None -> Res.string.harmony_random
    PaletteHarmony.Analogous -> Res.string.harmony_analogous
    PaletteHarmony.Complementary -> Res.string.harmony_complementary
    PaletteHarmony.Monochromatic -> Res.string.harmony_monochromatic
}
