package com.jesstoselli.ohuhuconverter.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.about_body
import ohuhuconverter.shared.generated.resources.about_title
import ohuhuconverter.shared.generated.resources.back_action
import ohuhuconverter.shared.generated.resources.catalog_version_label
import ohuhuconverter.shared.generated.resources.direction_notice
import ohuhuconverter.shared.generated.resources.unofficial_notice
import org.jetbrains.compose.resources.stringResource

@Composable
fun AboutScreen(
    catalogVersion: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
        ) {
            Text("←  ${stringResource(Res.string.back_action)}")
        }
        Text(
            text = stringResource(Res.string.about_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(Res.string.about_body),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(Res.string.direction_notice),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text(
            text = stringResource(Res.string.catalog_version_label, catalogVersion),
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            text = stringResource(Res.string.unofficial_notice),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
