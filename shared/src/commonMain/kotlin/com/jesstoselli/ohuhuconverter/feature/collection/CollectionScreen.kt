package com.jesstoselli.ohuhuconverter.feature.collection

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteEntry
import com.jesstoselli.ohuhuconverter.feature.search.SearchResultCard
import com.jesstoselli.ohuhuconverter.feature.sets.MarkerSetListing
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.collection_count
import ohuhuconverter.shared.generated.resources.collection_empty
import ohuhuconverter.shared.generated.resources.collection_intro
import ohuhuconverter.shared.generated.resources.collection_storage_error
import ohuhuconverter.shared.generated.resources.collection_title
import ohuhuconverter.shared.generated.resources.ohuhu_logo
import ohuhuconverter.shared.generated.resources.sort_code_ascending
import ohuhuconverter.shared.generated.resources.sort_code_descending
import ohuhuconverter.shared.generated.resources.sort_color_group
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CollectionScreen(
    entries: List<PaletteEntry>,
    setListings: List<MarkerSetListing>,
    setOwnership: (Collection<String>) -> SetOwnership,
    onSetToggle: (Collection<String>) -> Unit,
    onMarkerSelected: (String) -> Unit,
    message: CollectionMessage?,
    modifier: Modifier = Modifier,
) {
    var sortName by rememberSaveable { mutableStateOf(CollectionSort.CodeAscending.name) }
    val sort = CollectionSort.valueOf(sortName)
    val sortedEntries = CollectionSorter.sort(entries, sort)
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(Res.drawable.ohuhu_logo), null, Modifier.size(50.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.collection_title), style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            stringResource(Res.string.collection_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (message == CollectionMessage.StorageError) {
            Text(
                stringResource(Res.string.collection_storage_error),
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyRow(
            modifier = Modifier.padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(setListings, key = { it.set.id }) { listing ->
                val ids = listing.markers.map { it.id }
                val ownership = setOwnership(ids)
                CollectionPill(
                    label = buildString {
                        append(listing.set.name)
                        when (ownership) {
                            SetOwnership.Complete -> append(" · ✓")
                            SetOwnership.Partial -> append(" · –")
                            SetOwnership.Empty -> Unit
                        }
                    },
                    selected = ownership == SetOwnership.Complete,
                    partial = ownership == SetOwnership.Partial,
                    onClick = { onSetToggle(ids) },
                )
            }
        }
        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SortPill(stringResource(Res.string.sort_code_ascending), sort == CollectionSort.CodeAscending) {
                    sortName = CollectionSort.CodeAscending.name
                }
            }
            item {
                SortPill(stringResource(Res.string.sort_code_descending), sort == CollectionSort.CodeDescending) {
                    sortName = CollectionSort.CodeDescending.name
                }
            }
            item {
                SortPill(stringResource(Res.string.sort_color_group), sort == CollectionSort.ColorGroup) {
                    sortName = CollectionSort.ColorGroup.name
                }
            }
        }
        Text(
            stringResource(Res.string.collection_count, entries.size),
            modifier = Modifier.padding(vertical = 12.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        if (sortedEntries.isEmpty()) {
            Text(
                stringResource(Res.string.collection_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sortedEntries, key = { it.marker.id }) { entry ->
                    SearchResultCard(
                        marker = entry.marker,
                        colorHex = entry.color.hex,
                        onClick = { onMarkerSelected(entry.marker.id) },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun CollectionPill(label: String, selected: Boolean, partial: Boolean, onClick: () -> Unit) {
    val color = when {
        selected -> MaterialTheme.colorScheme.primary
        partial -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = color,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (selected) color else MaterialTheme.colorScheme.outline),
    ) {
        Text(label, Modifier.padding(horizontal = 14.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SortPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(label, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium)
    }
}
