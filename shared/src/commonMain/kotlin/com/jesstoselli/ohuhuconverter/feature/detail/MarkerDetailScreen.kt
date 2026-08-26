package com.jesstoselli.ohuhuconverter.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.ChiselColorBand
import com.jesstoselli.ohuhuconverter.designsystem.MarkerCode
import com.jesstoselli.ohuhuconverter.platform.ClipboardWriter
import com.jesstoselli.ohuhuconverter.feature.palette.AddToPaletteResult
import ohuhuconverter.shared.generated.resources.add_to_collection
import ohuhuconverter.shared.generated.resources.add_to_palette
import ohuhuconverter.shared.generated.resources.added_to_palette
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.back_action
import ohuhuconverter.shared.generated.resources.brightness_label
import ohuhuconverter.shared.generated.resources.color_values_title
import ohuhuconverter.shared.generated.resources.copied_confirmation
import ohuhuconverter.shared.generated.resources.copy_action
import ohuhuconverter.shared.generated.resources.current_code_label
import ohuhuconverter.shared.generated.resources.former_code_label
import ohuhuconverter.shared.generated.resources.incoming_matches_title
import ohuhuconverter.shared.generated.resources.palette_duplicate_color
import ohuhuconverter.shared.generated.resources.palette_full
import ohuhuconverter.shared.generated.resources.palette_storage_error
import ohuhuconverter.shared.generated.resources.remove_from_collection
import ohuhuconverter.shared.generated.resources.outgoing_matches_title
import ohuhuconverter.shared.generated.resources.sets_title
import ohuhuconverter.shared.generated.resources.view_palette
import org.jetbrains.compose.resources.stringResource

@Composable
fun MarkerDetailScreen(
    state: MarkerDetailState,
    clipboardWriter: ClipboardWriter,
    onBack: () -> Unit,
    onMarkerSelected: (String) -> Unit,
    onSetSelected: (String) -> Unit,
    inCollection: Boolean = false,
    onCollectionToggle: () -> Unit = {},
    onAddToPalette: () -> AddToPaletteResult = { AddToPaletteResult.Missing },
    onViewPalette: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var copiedValue by remember(state.selectedMarker.id) { mutableStateOf<String?>(null) }
    var paletteResult by remember(state.selectedMarker.id) { mutableStateOf<AddToPaletteResult?>(null) }
    val currentCodeLabel = stringResource(Res.string.current_code_label)
    val formerCodeLabel = stringResource(Res.string.former_code_label)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
        ) {
            Text("←  ${stringResource(Res.string.back_action)}")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            state.colorMetadata?.let {
                ChiselColorBand(hex = it.hex)
                Spacer(Modifier.padding(start = 16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                MarkerCode(state.selectedMarker.code)
                state.selectedMarker.name?.let { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.currentIdentity != null && state.colorMetadata != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCollectionToggle, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (inCollection) Res.string.remove_from_collection else Res.string.add_to_collection))
                }
                Button(
                    onClick = { paletteResult = onAddToPalette() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.add_to_palette))
                }
                when (paletteResult) {
                    AddToPaletteResult.Added -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(Res.string.added_to_palette), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onViewPalette) { Text(stringResource(Res.string.view_palette)) }
                    }
                    AddToPaletteResult.Duplicate -> FeedbackText(stringResource(Res.string.palette_duplicate_color))
                    AddToPaletteResult.Full -> FeedbackText(stringResource(Res.string.palette_full))
                    AddToPaletteResult.Missing, AddToPaletteResult.StorageError ->
                        FeedbackText(stringResource(Res.string.palette_storage_error))
                    null -> Unit
                }
            }
        }

        state.currentIdentity?.let { marker ->
            IdentityRow(
                label = currentCodeLabel,
                code = marker.code,
                onCopy = {
                    clipboardWriter.write(currentCodeLabel, marker.code)
                    copiedValue = marker.code
                },
            )
        }
        state.formerIdentity?.let { marker ->
            IdentityRow(
                label = formerCodeLabel,
                code = marker.code,
                onCopy = {
                    clipboardWriter.write(formerCodeLabel, marker.code)
                    copiedValue = marker.code
                },
            )
        }
        if (copiedValue != null) {
            Text(
                text = "${stringResource(Res.string.copied_confirmation)}: $copiedValue",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.colorMetadata?.let { color ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Text(
                text = stringResource(Res.string.color_values_title),
                style = MaterialTheme.typography.titleMedium,
            )
            ValueRow("HEX", color.hex) {
                clipboardWriter.write("HEX", color.hex)
                copiedValue = color.hex
            }
            ValueRow("RGB", "${color.rgb.red}, ${color.rgb.green}, ${color.rgb.blue}")
            ValueRow(
                "CMYK",
                "${color.cmyk.cyan}, ${color.cmyk.magenta}, ${color.cmyk.yellow}, ${color.cmyk.black}",
            )
            ValueRow(stringResource(Res.string.brightness_label), color.brightness.toString())
        }

        if (state.markerSets.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Text(
                text = stringResource(Res.string.sets_title, state.markerSets.size),
                style = MaterialTheme.typography.titleMedium,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.markerSets.forEach { markerSet ->
                    Surface(
                        onClick = { onSetSelected(markerSet.id) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = markerSet.name,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        DirectionalMatches(
            title = stringResource(Res.string.outgoing_matches_title),
            matches = state.outgoingMatches,
            onMarkerSelected = onMarkerSelected,
        )
        DirectionalMatches(
            title = stringResource(Res.string.incoming_matches_title),
            matches = state.incomingMatches,
            onMarkerSelected = onMarkerSelected,
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun FeedbackText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun IdentityRow(label: String, code: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MarkerCode(code)
        }
        TextButton(onClick = onCopy) { Text(stringResource(Res.string.copy_action)) }
    }
}

@Composable
private fun ValueRow(label: String, value: String, onCopy: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(0.35f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(0.65f),
            style = MaterialTheme.typography.labelMedium,
        )
        onCopy?.let {
            TextButton(onClick = it) { Text(stringResource(Res.string.copy_action)) }
        }
    }
}
