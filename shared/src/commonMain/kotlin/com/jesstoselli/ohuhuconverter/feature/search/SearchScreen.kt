package com.jesstoselli.ohuhuconverter.feature.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorSection
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorUiState
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoPaletteUiState
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceKind
import com.jesstoselli.ohuhuconverter.search.SearchGroup
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.about_action
import ohuhuconverter.shared.generated.resources.clear_search
import ohuhuconverter.shared.generated.resources.converter_wordmark
import ohuhuconverter.shared.generated.resources.copic_group
import ohuhuconverter.shared.generated.resources.current_ohuhu_group
import ohuhuconverter.shared.generated.resources.former_ohuhu_group
import ohuhuconverter.shared.generated.resources.landing_body
import ohuhuconverter.shared.generated.resources.landing_title
import ohuhuconverter.shared.generated.resources.no_results_body
import ohuhuconverter.shared.generated.resources.no_results_title
import ohuhuconverter.shared.generated.resources.ohuhu_logo
import ohuhuconverter.shared.generated.resources.search_examples
import ohuhuconverter.shared.generated.resources.search_hint
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchScreen(
    state: SearchUiState,
    colorHexByMarkerId: Map<String, String>,
    nearestColorState: NearestColorUiState,
    onNearestQueryChanged: (String) -> Unit,
    onFindNearest: () -> Unit,
    photoState: PhotoPaletteUiState,
    onPhotoSourceSelected: (PhotoSourceKind) -> Unit,
    onRemovePhoto: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onMarkerSelected: (String) -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(Res.drawable.ohuhu_logo),
                contentDescription = null,
                modifier = Modifier.size(58.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.converter_wordmark),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            TextButton(onClick = onAbout) {
                Text(stringResource(Res.string.about_action))
            }
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            label = { Text(stringResource(Res.string.search_hint)) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    TextButton(onClick = { onQueryChanged("") }) {
                        Text(stringResource(Res.string.clear_search))
                    }
                }
            },
        )
        Spacer(Modifier.height(18.dp))

        when (val content = state.content) {
            SearchContent.Landing -> LandingContent(
                nearestColorState = nearestColorState,
                onNearestQueryChanged = onNearestQueryChanged,
                onFindNearest = onFindNearest,
                photoState = photoState,
                onPhotoSourceSelected = onPhotoSourceSelected,
                onRemovePhoto = onRemovePhoto,
                onMarkerSelected = onMarkerSelected,
            )
            SearchContent.NoResults -> NoResultsContent()
            is SearchContent.Results -> ResultsContent(
                groups = content.groups,
                colorHexByMarkerId = colorHexByMarkerId,
                onMarkerSelected = onMarkerSelected,
            )
        }
    }
}

@Composable
private fun LandingContent(
    nearestColorState: NearestColorUiState,
    onNearestQueryChanged: (String) -> Unit,
    onFindNearest: () -> Unit,
    photoState: PhotoPaletteUiState,
    onPhotoSourceSelected: (PhotoSourceKind) -> Unit,
    onRemovePhoto: () -> Unit,
    onMarkerSelected: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberLazyListState(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "landing-intro") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.landing_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(Res.string.landing_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(Res.string.search_examples),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "nearest-colors") {
            NearestColorSection(
                state = nearestColorState,
                onQueryChanged = onNearestQueryChanged,
                onSearch = onFindNearest,
                onMarkerSelected = onMarkerSelected,
                photoState = photoState,
                onPhotoSourceSelected = onPhotoSourceSelected,
                onRemovePhoto = onRemovePhoto,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            )
        }
        item(key = "landing-bottom-space") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun NoResultsContent() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.no_results_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(Res.string.no_results_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResultsContent(
    groups: List<SearchGroup>,
    colorHexByMarkerId: Map<String, String>,
    onMarkerSelected: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberLazyListState(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        groups.forEach { group ->
            item(key = "heading:${group.system}") {
                Column {
                    Text(
                        text = stringResource(group.system.headingResource()),
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
            items(group.hits, key = { it.marker.id }) { hit ->
                SearchResultCard(
                    marker = hit.marker,
                    colorHex = colorHexByMarkerId[hit.marker.id],
                    onClick = { onMarkerSelected(hit.marker.id) },
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun MarkerSystem.headingResource(): StringResource = when (this) {
    MarkerSystem.OhuhuCurrent -> Res.string.current_ohuhu_group
    MarkerSystem.OhuhuFormer -> Res.string.former_ohuhu_group
    MarkerSystem.Copic -> Res.string.copic_group
}
