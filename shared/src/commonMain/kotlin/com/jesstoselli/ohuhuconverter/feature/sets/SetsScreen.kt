package com.jesstoselli.ohuhuconverter.feature.sets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.feature.search.SearchResultCard
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.add_full_set
import ohuhuconverter.shared.generated.resources.ohuhu_logo
import ohuhuconverter.shared.generated.resources.collection_empty
import ohuhuconverter.shared.generated.resources.collection_only
import ohuhuconverter.shared.generated.resources.remove_full_set
import ohuhuconverter.shared.generated.resources.sets_intro
import ohuhuconverter.shared.generated.resources.sets_title_screen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SetsScreen(
    state: MarkerSetBrowserState,
    selectedSetId: String?,
    colorHexByMarkerId: Map<String, String>,
    onSetSelected: (String) -> Unit,
    onMarkerSelected: (String) -> Unit,
    collectionOnly: Boolean = false,
    ownedMarkerIds: Set<String> = emptySet(),
    onCollectionOnlyChanged: (Boolean) -> Unit = {},
    onSetToggle: (Collection<String>) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val selectedListing = selectedSetId?.let(state::listing) ?: state.listings.firstOrNull()
    val selectorState = rememberLazyListState()

    LaunchedEffect(selectedListing?.set?.id) {
        val selectedIndex = state.listings.indexOfFirst { it.set.id == selectedListing?.set?.id }
        if (selectedIndex >= 0) selectorState.animateScrollToItem(selectedIndex)
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(Res.drawable.ohuhu_logo),
                contentDescription = null,
                modifier = Modifier.size(50.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.sets_title_screen),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        Text(
            text = stringResource(Res.string.sets_intro),
            modifier = Modifier.padding(bottom = 14.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(Res.string.collection_only), style = MaterialTheme.typography.labelLarge)
            Switch(checked = collectionOnly, onCheckedChange = onCollectionOnlyChanged)
        }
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
        selectedListing?.let { listing ->
            val markerIds = listing.markers.map { it.id }
            val ownsFullSet = markerIds.isNotEmpty() && markerIds.all { it in ownedMarkerIds }
            val visibleMarkers = if (collectionOnly) {
                listing.markers.filter { it.id in ownedMarkerIds }
            } else {
                listing.markers
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = listing.set.name, style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onSetToggle(markerIds) }) {
                    Text(
                        text = stringResource(
                            if (ownsFullSet) Res.string.remove_full_set else Res.string.add_full_set,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (visibleMarkers.isEmpty()) {
                Text(
                    stringResource(Res.string.collection_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = rememberLazyListState(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleMarkers, key = { it.id }) { marker ->
                    SearchResultCard(
                        marker = marker,
                        colorHex = colorHexByMarkerId[marker.id],
                        onClick = { onMarkerSelected(marker.id) },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick),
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
