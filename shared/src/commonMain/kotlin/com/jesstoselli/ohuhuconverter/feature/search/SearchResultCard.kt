package com.jesstoselli.ohuhuconverter.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.designsystem.ChiselColorBand
import com.jesstoselli.ohuhuconverter.designsystem.MarkerCode
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.ReviewStatus
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.copic_accessibility
import ohuhuconverter.shared.generated.resources.current_ohuhu_accessibility
import ohuhuconverter.shared.generated.resources.former_ohuhu_accessibility
import ohuhuconverter.shared.generated.resources.needs_review_badge
import ohuhuconverter.shared.generated.resources.source_only_badge
import ohuhuconverter.shared.generated.resources.unnamed_color
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchResultCard(
    marker: MarkerIdentity,
    colorHex: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val systemLabel = marker.system.accessibleLabel()
    val name = marker.name ?: stringResource(Res.string.unnamed_color)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .semantics { contentDescription = "${marker.code}, $systemLabel, $name" }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (colorHex != null) {
                ChiselColorBand(hex = colorHex, modifier = Modifier.heightIn(max = 52.dp))
                Spacer(Modifier.width(14.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                MarkerCode(marker.code)
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (marker.reviewStatus == ReviewStatus.NeedsReview) {
                    ResultBadge(stringResource(Res.string.needs_review_badge))
                }
                if (marker.sourceOnly) {
                    ResultBadge(stringResource(Res.string.source_only_badge))
                }
            }
        }
    }
}

@Composable
private fun ResultBadge(text: String) {
    Box(
        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun MarkerSystem.accessibleLabel(): String = stringResource(
    when (this) {
        MarkerSystem.OhuhuCurrent -> Res.string.current_ohuhu_accessibility
        MarkerSystem.OhuhuFormer -> Res.string.former_ohuhu_accessibility
        MarkerSystem.Copic -> Res.string.copic_accessibility
    },
)
