package com.jesstoselli.ohuhuconverter.feature.nearest

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.ChiselColorBand
import com.jesstoselli.ohuhuconverter.designsystem.MarkerCode
import com.jesstoselli.ohuhuconverter.designsystem.parseHexColor
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoPaletteSection
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoPaletteUiState
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceKind
import kotlin.math.round
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.find_nearest_action
import ohuhuconverter.shared.generated.resources.nearest_copic_reference
import ohuhuconverter.shared.generated.resources.nearest_disclaimer
import ohuhuconverter.shared.generated.resources.nearest_distance
import ohuhuconverter.shared.generated.resources.nearest_former_code
import ohuhuconverter.shared.generated.resources.nearest_hex_hint
import ohuhuconverter.shared.generated.resources.nearest_hex_invalid
import ohuhuconverter.shared.generated.resources.nearest_intro
import ohuhuconverter.shared.generated.resources.nearest_results_title
import ohuhuconverter.shared.generated.resources.nearest_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun NearestColorSection(
    state: NearestColorUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onMarkerSelected: (String) -> Unit,
    photoState: PhotoPaletteUiState,
    onPhotoSourceSelected: (PhotoSourceKind) -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text(stringResource(Res.string.nearest_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(Res.string.nearest_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .background(
                        parseHexColor(state.query) ?: MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(12.dp),
                    ),
            )
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChanged,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(Res.string.nearest_hex_hint)) },
                placeholder = { Text("#8FD3D8") },
                singleLine = true,
                isError = result is NearestColorResult.InvalidHex,
                supportingText = if (result is NearestColorResult.InvalidHex) {
                    { Text(stringResource(Res.string.nearest_hex_invalid)) }
                } else null,
            )
        }
        Button(onClick = onSearch, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(Res.string.find_nearest_action))
        }
        if (result is NearestColorResult.Success) {
            Text(
                stringResource(Res.string.nearest_results_title),
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            result.matches.forEach { match ->
                NearestColorCard(match, onClick = { onMarkerSelected(match.currentMarker.id) })
            }
            Text(
                stringResource(Res.string.nearest_disclaimer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PhotoPaletteSection(
            state = photoState,
            onSourceSelected = onPhotoSourceSelected,
            onRemovePhoto = onRemovePhoto,
            onMarkerSelected = onMarkerSelected,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun NearestColorCard(match: NearestColorMatch, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChiselColorBand(hex = match.color.hex)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MarkerCode(match.currentMarker.code)
                Text(
                    match.currentMarker.name ?: match.currentMarker.code,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                match.formerMarker?.let {
                    Text(
                        stringResource(Res.string.nearest_former_code, it.code),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (match.copicReferences.isNotEmpty()) {
                    Text(
                        stringResource(
                            Res.string.nearest_copic_reference,
                            match.copicReferences.joinToString { it.code },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                stringResource(Res.string.nearest_distance, roundedDistance(match.deltaE)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun roundedDistance(distance: Double): String = (round(distance * 10.0) / 10.0).toString()
