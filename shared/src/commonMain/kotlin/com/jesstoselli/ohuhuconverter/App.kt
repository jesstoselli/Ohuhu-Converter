package com.jesstoselli.ohuhuconverter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import com.jesstoselli.ohuhuconverter.feature.search.SearchScreen
import com.jesstoselli.ohuhuconverter.feature.search.SearchStateHolder
import com.jesstoselli.ohuhuconverter.feature.sets.MarkerSetBrowserFactory
import com.jesstoselli.ohuhuconverter.navigation.AppNavigator
import com.jesstoselli.ohuhuconverter.navigation.Destination
import com.jesstoselli.ohuhuconverter.platform.rememberClipboardWriter
import com.jesstoselli.ohuhuconverter.search.SearchIndex
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.catalog_error_body
import ohuhuconverter.shared.generated.resources.catalog_error_title
import ohuhuconverter.shared.generated.resources.loading_catalog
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
            Box(modifier = Modifier.fillMaxSize().safeContentPadding()) {
                when (val state = loadState) {
                    AppLoadState.Loading -> LoadingContent()
                    AppLoadState.Error -> CatalogErrorContent()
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
    val clipboard = rememberClipboardWriter()
    val colorHexByMarkerId = remember(catalog) {
        buildMap {
            catalog.ohuhuColors.forEach { color ->
                put(color.currentMarkerId, color.hex)
                put(color.formerMarkerId, color.hex)
            }
        }
    }

    BackHandler(enabled = navigator.canGoBack) {
        navigator.goBack()
    }

    val current = navigator.current
    saveableStateHolder.SaveableStateProvider(current.saveableStateKey) {
        when (current) {
            Destination.Search -> SearchScreen(
                state = searchHolder.state,
                setBrowserState = setBrowserState,
                colorHexByMarkerId = colorHexByMarkerId,
                onQueryChanged = searchHolder::updateQuery,
                onMarkerSelected = navigator::openDetail,
                onAbout = navigator::openAbout,
            )
            Destination.About -> AboutScreen(
                catalogVersion = catalog.metadata.catalogVersion,
                onBack = { navigator.goBack() },
            )
            is Destination.Detail -> MarkerDetailScreen(
                state = detailFactory.create(current.markerId),
                clipboardWriter = clipboard,
                onBack = { navigator.goBack() },
                onMarkerSelected = navigator::openDetail,
            )
        }
    }
}

private val Destination.saveableStateKey: String
    get() = when (this) {
        Destination.Search -> "search"
        Destination.About -> "about"
        is Destination.Detail -> "detail:$markerId"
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
