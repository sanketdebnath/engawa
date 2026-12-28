package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SearchBackHandler
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import org.jetbrains.compose.resources.stringResource as sharedString

interface CatalogListener {

	fun onBack()

	fun onFilterClick()

	fun onSearch(query: String)

	fun onSiteClick(site: CatalogSite)

	fun onAddClick(site: CatalogSite)

	fun onBrokenShownChange(isShown: Boolean)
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
				if (state.workingCount == 0) {
					wideItem("empty") { NothingFound(isSearch = query.isNotBlank()) }
				}
				for (section in state.sections) {
					if (section.kind != CatalogSectionKind.BROKEN) {
						siteSection(section, state.canChange, filter.locale, listener)
					}
				}
				if (state.brokenCount > 0) {
					wideItem("broken") {
						BrokenSwitch(state.brokenCount, filter.isBrokenShown, listener::onBrokenShownChange)
					}
					state.sections.find { it.kind == CatalogSectionKind.BROKEN }?.let {
						siteSection(it, canChange = false, filter.locale, listener)
					}
				}
			}
			FastScroller(gridState, gridPadding)
		}
	}
}

private fun LazyGridScope.wideItem(key: String, content: @Composable () -> Unit) {
	item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

private fun LazyGridScope.siteSection(
	section: CatalogSection,
	canChange: Boolean,
	locale: String?,
	listener: CatalogListener,
) {
	val kind = section.kind
	wideItem("title_${kind.name}") {
		Column(Modifier.padding(top = 14.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			SectionTitle(sharedString(kind.title))
			if (kind == CatalogSectionKind.SEVERAL_VERSIONS && canChange) {
				Text(
					text = stringResource(R.string.catalogue_section_versions_hint),
					modifier = Modifier.padding(horizontal = 2.dp),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
	items(
		items = section.sites,
		// A site can have working and broken versions, which are in different sections
		key = { site -> "${kind.name}/${site.id.name}/${site.id.title}" },
		contentType = { "site" },
	) { site ->
		SiteTile(
			site = site,
			source = site.versionFor(locale).source,
			isBroken = kind == CatalogSectionKind.BROKEN,
			canChange = canChange,
			onOpen = { listener.onSiteClick(site) },
			onAdd = { listener.onAddClick(site) },
		)
	}
}

@Composable
private fun Headline(count: Int, locale: String?, onLanguageClick: () -> Unit) {
	val language = locale?.toLocale().getDisplayName(LocalContext.current)
	Row(
		modifier = Modifier.padding(bottom = 14.dp),
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalAlignment = Alignment.Bottom,
	) {
		Text(
			text = when {
				locale == null -> pluralStringResource(R.plurals.catalogue_working, count, count)
				locale.isEmpty() -> pluralStringResource(R.plurals.catalogue_working_many, count, count)
				else -> pluralStringResource(R.plurals.catalogue_working_in, count, count, language)
			},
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

@Composable
private fun NothingFound(isSearch: Boolean) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 32.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Text(stringResource(R.string.nothing_found), style = MaterialTheme.typography.headlineSmall)
		Text(
			text = stringResource(
				if (isSearch) R.string.no_manga_sources_found else R.string.catalogue_nothing_hint,
			),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun BrokenSwitch(count: Int, isShown: Boolean, onChange: (Boolean) -> Unit) {
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 14.dp),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Icon(painterResource(R.drawable.ic_eye_off), contentDescription = null)
				Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Text(
						text = pluralStringResource(R.plurals.catalogue_broken, count, count),
						style = MaterialTheme.typography.titleSmall,
					)
					Text(
						text = stringResource(R.string.catalogue_broken_hint),
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
			TonalButton(
				title = stringResource(
					if (isShown) R.string.catalogue_broken_hide else R.string.catalogue_broken_show,
				),
				onClick = { onChange(!isShown) },
			)
		}
	}
}
