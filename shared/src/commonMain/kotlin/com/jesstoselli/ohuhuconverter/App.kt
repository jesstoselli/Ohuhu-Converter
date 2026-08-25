package com.jesstoselli.ohuhuconverter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import com.jesstoselli.ohuhuconverter.catalog.BundledCatalogRepository
import com.jesstoselli.ohuhuconverter.designsystem.OhuhuConverterTheme
import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.feature.about.AboutScreen
import com.jesstoselli.ohuhuconverter.feature.detail.MarkerDetailScreen
import com.jesstoselli.ohuhuconverter.feature.detail.MarkerDetailStateFactory
import com.jesstoselli.ohuhuconverter.feature.favorites.FavoriteDetailScreen
import com.jesstoselli.ohuhuconverter.feature.favorites.FavoritePaletteRepository
import com.jesstoselli.ohuhuconverter.feature.favorites.FavoritesScreen
import com.jesstoselli.ohuhuconverter.feature.favorites.FavoritesStateHolder
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorFinder
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorStateHolder
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteGenerator
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteScreen
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteSettings
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteStateHolder
import com.jesstoselli.ohuhuconverter.feature.search.SearchScreen
import com.jesstoselli.ohuhuconverter.feature.search.SearchStateHolder
import com.jesstoselli.ohuhuconverter.feature.sets.MarkerSetBrowserFactory
import com.jesstoselli.ohuhuconverter.feature.sets.SetsScreen
import com.jesstoselli.ohuhuconverter.navigation.AppNavigator
import com.jesstoselli.ohuhuconverter.navigation.Destination
import com.jesstoselli.ohuhuconverter.platform.rememberClipboardWriter
import com.jesstoselli.ohuhuconverter.platform.currentEpochMillis
import com.jesstoselli.ohuhuconverter.platform.rememberFavoritePaletteStorage
import com.jesstoselli.ohuhuconverter.search.SearchIndex
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.catalog_error_body
import ohuhuconverter.shared.generated.resources.catalog_error_title
import ohuhuconverter.shared.generated.resources.converter_tab
import ohuhuconverter.shared.generated.resources.favorite_automatic_name
import ohuhuconverter.shared.generated.resources.favorites_tab
import ohuhuconverter.shared.generated.resources.loading_catalog
import ohuhuconverter.shared.generated.resources.palette_tab
import ohuhuconverter.shared.generated.resources.sets_tab
import org.jetbrains.compose.resources.stringResource

@Composable
fun App() {
    OhuhuConverterTheme {
        var loadState by remember { mutableStateOf<AppLoadState>(AppLoadState.Loading) }
        LaunchedEffect(Unit) {
            BundledCatalogRepository().load().fold(
                onSuccess = { loadState = AppLoadState.Ready(it) },
                onFailure = { loadState = AppLoadState.Error },
            )
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = loadState) {
                    AppLoadState.Loading -> Box(Modifier.fillMaxSize().safeContentPadding()) {
                        LoadingContent()
                    }
                    AppLoadState.Error -> Box(Modifier.fillMaxSize().safeContentPadding()) {
                        CatalogErrorContent()
                    }
                    is AppLoadState.Ready -> ReadyApp(state.catalog)
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
@Suppress("DEPRECATION")
private fun ReadyApp(catalog: Catalog) {
    val navigator = remember(catalog) { AppNavigator() }
    val saveableStateHolder = rememberSaveableStateHolder()
    val searchHolder = remember(catalog) { SearchStateHolder(SearchIndex(catalog)) }
    val detailFactory = remember(catalog) { MarkerDetailStateFactory(catalog) }
    val setBrowserState = remember(catalog) { MarkerSetBrowserFactory(catalog).create() }
    val paletteGenerator = remember(catalog) { PaletteGenerator(catalog) }
    val nearestColorHolder = remember(catalog) { NearestColorStateHolder(NearestColorFinder(catalog)) }
    val paletteHolder = remember(catalog) { PaletteStateHolder(paletteGenerator) }
    val favoriteStorage = rememberFavoritePaletteStorage()
    val favoriteRepository = remember(favoriteStorage) {
        FavoritePaletteRepository(favoriteStorage, now = ::currentEpochMillis)
    }
    val favoritesHolder = remember(catalog, favoriteRepository) {
        FavoritesStateHolder(favoriteRepository, paletteGenerator)
    }
    var selectedSetId by rememberSaveable(setBrowserState.initialSetId) {
        mutableStateOf(setBrowserState.initialSetId)
    }
    var selectedRootTabName by rememberSaveable { mutableStateOf(RootTab.Converter.name) }
    val selectedRootTab = RootTab.valueOf(selectedRootTabName)
    val clipboard = rememberClipboardWriter()
    val colorHexByMarkerId = remember(catalog) {
        buildMap {
            catalog.ohuhuColors.forEach { color ->
                put(color.currentMarkerId, color.hex)
                put(color.formerMarkerId, color.hex)
            }
        }
    }

    BackHandler(enabled = navigator.canGoBack || selectedRootTab != RootTab.Converter) {
        if (navigator.canGoBack) navigator.goBack() else selectedRootTabName = RootTab.Converter.name
    }

    val current = navigator.current
    Scaffold(
        bottomBar = {
            if (current == Destination.Search) {
                RootNavigationBar(
                    selected = selectedRootTab,
                    onSelected = { selectedRootTabName = it.name },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            if (current == Destination.Search) {
                saveableStateHolder.SaveableStateProvider("root:${selectedRootTab.name}") {
                    when (selectedRootTab) {
                        RootTab.Converter -> SearchScreen(
                            state = searchHolder.state,
                            colorHexByMarkerId = colorHexByMarkerId,
                            nearestColorState = nearestColorHolder.state,
                            onNearestQueryChanged = nearestColorHolder::updateQuery,
                            onFindNearest = nearestColorHolder::search,
                            onQueryChanged = searchHolder::updateQuery,
                            onMarkerSelected = navigator::openDetail,
                            onAbout = navigator::openAbout,
                        )
                        RootTab.Sets -> SetsScreen(
                            state = setBrowserState,
                            selectedSetId = selectedSetId,
                            colorHexByMarkerId = colorHexByMarkerId,
                            onSetSelected = { selectedSetId = it },
                            onMarkerSelected = navigator::openDetail,
                        )
                        RootTab.Palette -> PaletteScreen(
                            holder = paletteHolder,
                            sets = paletteGenerator.sets,
                            automaticFavoriteName = stringResource(
                                Res.string.favorite_automatic_name,
                                favoritesHolder.nextAutomaticIndex,
                            ),
                            saveMessage = favoritesHolder.state.message,
                            onSavePalette = { favoritesHolder.save(paletteHolder.state, it) },
                            onSaveMessageShown = favoritesHolder::clearMessage,
                        )
                        RootTab.Favorites -> FavoritesScreen(
                            favorites = favoritesHolder.state.favorites,
                            entriesFor = favoritesHolder::entriesFor,
                            onFavoriteSelected = navigator::openFavoriteDetail,
                        )
                    }
                }
            } else {
                saveableStateHolder.SaveableStateProvider(current.saveableStateKey) {
                    when (current) {
                        Destination.Search -> Unit
                        Destination.About -> AboutScreen(
                            catalogVersion = catalog.metadata.catalogVersion,
                            onBack = { navigator.goBack() },
                        )
                        is Destination.Detail -> MarkerDetailScreen(
                            state = detailFactory.create(current.markerId),
                            clipboardWriter = clipboard,
                            onBack = { navigator.goBack() },
                            onMarkerSelected = navigator::openDetail,
                            onSetSelected = { setId ->
                                selectedSetId = setId
                                selectedRootTabName = RootTab.Sets.name
                                navigator.returnToSearch()
                            },
                        )
                        is Destination.FavoriteDetail -> {
                            val favorite = favoritesHolder.state.favorites
                                .firstOrNull { it.id == current.favoriteId }
                            if (favorite == null) {
                                LaunchedEffect(current.favoriteId) { navigator.goBack() }
                            } else {
                                FavoriteDetailScreen(
                                    favorite = favorite,
                                    entries = favoritesHolder.entriesFor(favorite),
                                    onBack = { navigator.goBack() },
                                    onUse = {
                                        paletteHolder.restore(
                                            settings = PaletteSettings(
                                                size = favorite.size,
                                                style = favorite.style,
                                                setId = favorite.setId,
                                            ),
                                            entries = favoritesHolder.entriesFor(favorite),
                                        )
                                        navigator.goBack()
                                        selectedRootTabName = RootTab.Palette.name
                                    },
                                    onRename = { favoritesHolder.rename(favorite.id, it) },
                                    onDelete = { favoritesHolder.remove(favorite.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RootNavigationBar(
    selected: RootTab,
    onSelected: (RootTab) -> Unit,
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(
            selected = selected == RootTab.Converter,
            onClick = { onSelected(RootTab.Converter) },
            icon = { Text("⇄", style = MaterialTheme.typography.titleMedium) },
            label = { Text(stringResource(Res.string.converter_tab)) },
            colors = itemColors,
        )
        NavigationBarItem(
            selected = selected == RootTab.Sets,
            onClick = { onSelected(RootTab.Sets) },
            icon = { Text("▦", style = MaterialTheme.typography.titleMedium) },
            label = { Text(stringResource(Res.string.sets_tab)) },
            colors = itemColors,
        )
        NavigationBarItem(
            selected = selected == RootTab.Palette,
            onClick = { onSelected(RootTab.Palette) },
            icon = { Text("▥", style = MaterialTheme.typography.titleMedium) },
            label = { Text(stringResource(Res.string.palette_tab)) },
            colors = itemColors,
        )
        NavigationBarItem(
            selected = selected == RootTab.Favorites,
            onClick = { onSelected(RootTab.Favorites) },
            icon = { Text("♡", style = MaterialTheme.typography.titleMedium) },
            label = { Text(stringResource(Res.string.favorites_tab)) },
            colors = itemColors,
        )
    }
}

private enum class RootTab {
    Converter,
    Sets,
    Palette,
    Favorites,
}

private val Destination.saveableStateKey: String
    get() = when (this) {
        Destination.Search -> "search"
        Destination.About -> "about"
        is Destination.Detail -> "detail:$markerId"
        is Destination.FavoriteDetail -> "favorite:$favoriteId"
    }

@Composable
private fun LoadingContent() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text(
            text = stringResource(Res.string.loading_catalog),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun CatalogErrorContent() {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(Res.string.catalog_error_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(Res.string.catalog_error_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private sealed interface AppLoadState {
    data object Loading : AppLoadState
    data object Error : AppLoadState
    data class Ready(val catalog: Catalog) : AppLoadState
}
