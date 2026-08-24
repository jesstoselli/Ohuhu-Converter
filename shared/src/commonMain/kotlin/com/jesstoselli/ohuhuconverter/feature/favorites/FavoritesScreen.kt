package com.jesstoselli.ohuhuconverter.feature.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.jesstoselli.ohuhuconverter.designsystem.parseHexColor
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteEntry
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.favorite_automatic_name
import ohuhuconverter.shared.generated.resources.favorite_color_count
import ohuhuconverter.shared.generated.resources.favorites_empty
import ohuhuconverter.shared.generated.resources.favorites_intro
import ohuhuconverter.shared.generated.resources.favorites_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun FavoritesScreen(
    favorites: List<FavoritePalette>,
    entriesFor: (FavoritePalette) -> List<PaletteEntry>,
    onFavoriteSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 22.dp)) {
                Text(stringResource(Res.string.favorites_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(Res.string.favorites_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (favorites.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(Res.string.favorites_empty),
                            modifier = Modifier.padding(28.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(favorites, key = FavoritePalette::id) { favorite ->
                val entries = entriesFor(favorite)
                val name = favorite.displayName()
                val count = stringResource(Res.string.favorite_color_count, entries.size)
                Surface(
                    onClick = { onFavoriteSelected(favorite.id) },
                    modifier = Modifier.fillMaxWidth().semantics {
                        contentDescription = "$name, $count"
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column {
                        FavoriteColorStrip(entries, Modifier.fillMaxWidth().height(72.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                count,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item { Box(Modifier.height(20.dp)) }
    }
}

@Composable
internal fun FavoritePalette.displayName(): String = customName
    ?: stringResource(Res.string.favorite_automatic_name, automaticIndex)

@Composable
internal fun FavoriteColorStrip(
    entries: List<PaletteEntry>,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        entries.forEach { entry ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(parseHexColor(entry.color.hex) ?: MaterialTheme.colorScheme.outline),
            )
        }
    }
}
