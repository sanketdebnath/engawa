package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SearchBackHandler
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane

interface CatalogListener : CatalogSiteListener {

	fun onBack()

	fun onFilterClick()

	fun onSearch(query: String)
}

/** @param state null while loading */
@Composable
fun CatalogScreen(
	state: CatalogState?,
	filter: SourcesCatalogFilter,
	isIncognito: Boolean,
	listener: CatalogListener,
) {
	var query by rememberSaveable { mutableStateOf("") }
	LaunchedEffect(query) { listener.onSearch(query) }
	SearchBackHandler(enabled = query.isNotEmpty()) { query = "" }
	SourceScreen(
		title = stringResource(R.string.source_add_many),
		onBack = listener::onBack,
		actions = {
			HeaderButton(
				icon = R.drawable.ic_tune,
				label = stringResource(R.string.catalogue_language_kind),
				isActive = filter.types.isNotEmpty() || filter.isNewOnly,
				onClick = listener::onFilterClick,
			)
		},
	) {
		if (state == null) {
			LoadingMark(Modifier.fillMaxSize())
			return@SourceScreen
		}
		val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
		val gridState = rememberLazyGridState()
		val gridPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 24.dp)
		val isTablet = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
		val searchField: @Composable (Modifier) -> Unit = { modifier ->
			SourceSearchField(
				text = query,
				label = stringResource(R.string.catalogue_find),
				isIncognito = isIncognito,
				onChange = { query = it },
				modifier = modifier,
			)
		}
		Box {
			LazyVerticalGrid(
				columns = GridCells.Adaptive(if (isTablet) 320.dp else 160.dp),
				modifier = Modifier.fillMaxSize(),
				state = gridState,
				contentPadding = gridPadding,
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				if (isTablet) {
					wideItem("search") {
						Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
							Box(Modifier.weight(1f)) {
								Headline(state.workingCount, filter.locale, listener::onFilterClick)
							}
							searchField(Modifier.width(420.dp))
						}
					}
				} else {
					wideItem("count") { Headline(state.workingCount, filter.locale, listener::onFilterClick) }
					wideItem("search") { searchField(Modifier) }
				}
				catalogSections(state, filter, isSearch = query.isNotBlank(), listener)
			}
			FastScroller(gridState, gridPadding)
		}
	}
}

@Composable
private fun Headline(count: Int, locale: String?, onLanguageClick: () -> Unit) {
	Row(
		modifier = Modifier.padding(bottom = 14.dp),
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalAlignment = Alignment.Bottom,
	) {
		Text(
			text = workingCountText(count, locale),
			modifier = Modifier.weight(1f),
			style = MaterialTheme.typography.headlineSmall.copy(
				fontSize = 34.sp,
				lineHeight = 38.sp,
				letterSpacing = (-0.02).em,
			),
		)
		PressableSurface(
			onClick = onLanguageClick,
			corners = Corners(28.dp),
			color = MaterialTheme.colorScheme.secondaryContainer,
			modifier = Modifier.size(56.dp),
		) {
			Icon(
				painter = painterResource(R.drawable.ic_language),
				contentDescription = stringResource(R.string.catalogue_language_kind),
				modifier = Modifier.padding(16.dp),
			)
		}
	}
}
