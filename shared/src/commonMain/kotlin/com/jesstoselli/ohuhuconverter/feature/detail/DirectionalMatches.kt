package com.jesstoselli.ohuhuconverter.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.MarkerCode
import com.jesstoselli.ohuhuconverter.domain.MatchQuality
import com.jesstoselli.ohuhuconverter.feature.search.accessibleLabel
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.approximate_badge
import org.jetbrains.compose.resources.stringResource

@Composable
fun DirectionalMatches(
    title: String,
    matches: List<ResolvedMatch>,
    onMarkerSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (matches.isEmpty()) return
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        matches.forEach { resolved ->
            Surface(
                onClick = { onMarkerSelected(resolved.marker.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MarkerCode(resolved.marker.code)
                        Text(
                            text = resolved.marker.name ?: resolved.marker.system.accessibleLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (resolved.match.quality == MatchQuality.Approximate) {
                        Text(
                            text = stringResource(Res.string.approximate_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
