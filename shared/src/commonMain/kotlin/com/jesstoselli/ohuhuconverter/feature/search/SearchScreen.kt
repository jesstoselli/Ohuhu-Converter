package com.jesstoselli.ohuhuconverter.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorSection
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorUiState
import com.jesstoselli.ohuhuconverter.feature.sets.MarkerSetBrowserState
import com.jesstoselli.ohuhuconverter.search.SearchGroup
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.about_action
import ohuhuconverter.shared.generated.resources.browse_sets_title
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
import ohuhuconverter.shared.generated.resources.set_color_count
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchScreen(
    state: SearchUiState,
    setBrowserState: MarkerSetBrowserState,
    colorHexByMarkerId: Map<String, String>,
    selectedSetId: String?,
    onSetSelected: (String) -> Unit,
    nearestColorState: NearestColorUiState,
    onNearestQueryChanged: (String) -> Unit,
    onFindNearest: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onMarkerSelected: (String) -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val setListState = rememberLazyListState()
    val setSelectorState = rememberLazyListState()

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
                state = setBrowserState,
                selectedSetId = selectedSetId,
                colorHexByMarkerId = colorHexByMarkerId,
                listState = setListState,
                selectorState = setSelectorState,
                onSetSelected = onSetSelected,
                nearestColorState = nearestColorState,
                onNearestQueryChanged = onNearestQueryChanged,
                onFindNearest = onFindNearest,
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
    state: MarkerSetBrowserState,
    selectedSetId: String?,
    colorHexByMarkerId: Map<String, String>,
    listState: LazyListState,
    selectorState: LazyListState,
    onSetSelected: (String) -> Unit,
    nearestColorState: NearestColorUiState,
    onNearestQueryChanged: (String) -> Unit,
    onFindNearest: () -> Unit,
    onMarkerSelected: (String) -> Unit,
) {
    val selectedListing = selectedSetId?.let(state::listing) ?: state.listings.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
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
        item(key = "sets-heading") {
            NearestColorSection(
                state = nearestColorState,
                onQueryChanged = onNearestQueryChanged,
                onSearch = onFindNearest,
                onMarkerSelected = onMarkerSelected,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            )
        }
        item(key = "sets-heading-label") {
            Text(
                text = stringResource(Res.string.browse_sets_title),
                modifier = Modifier.padding(top = 14.dp),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        item(key = "set-selector") {
            LazyRow(
                state = selectorState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.listings, key = { it.set.id }) { listing ->
                    SetPill(
                        label = listing.set.name,
                        selected = listing.set.id == selectedListing?.set?.id,
                        onClick = { onSetSelected(listing.set.id) },
                    )
                }
            }
        }
        selectedListing?.let { listing ->
            item(key = "selected-set:${listing.set.id}") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = listing.set.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(Res.string.set_color_count, listing.markers.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(listing.markers, key = { marker -> marker.id }) { marker ->
                SearchResultCard(
                    marker = marker,
                    colorHex = colorHexByMarkerId[marker.id],
                    onClick = { onMarkerSelected(marker.id) },
                )
            }
        }
        item(key = "sets-bottom-space") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.selectable(
            selected = selected,
            role = Role.Tab,
            onClick = onClick,
        ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge,
        )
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
