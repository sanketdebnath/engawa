package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.catalogue_filter
import io.github.sanketdebnath.engawa.settings.sources.catalog.CatalogFilterSections
import io.github.sanketdebnath.engawa.settings.sources.catalog.CatalogSite
import io.github.sanketdebnath.engawa.settings.sources.catalog.CatalogSiteListener
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcesCatalogFilter
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcesCatalogViewModel
import io.github.sanketdebnath.engawa.settings.sources.catalog.catalogSections
import io.github.sanketdebnath.engawa.settings.sources.catalog.workingCountText
import io.github.sanketdebnath.engawa.ui.resources.catalogue_find
import io.github.sanketdebnath.engawa.ui.resources.catalogue_language_kind
import io.github.sanketdebnath.engawa.ui.resources.catalogue_show
import io.github.sanketdebnath.engawa.ui.resources.ic_language
import io.github.sanketdebnath.engawa.ui.resources.source_add_many
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

fun Page.Catalogue.model(library: Library): SourcesCatalogViewModel =
	models.viewModel("catalogue") { library.discovery.catalogueViewModel() }

/** Every source that can be added. */
@Composable
fun CatalogueScreen(page: Page.Catalogue, library: Library, state: WindowState) {
	val model = page.model(library)
	LaunchedEffect(page.query) { model.performSearch(page.query) }
	val content by model.content.collectAsState()
	val filter by model.appliedFilter.collectAsState()
	val listener = remember(model, state) { CatalogueActions(model, state) }
	val grid = rememberLazyGridState()
	Box(Modifier.fillMaxSize()) {
		Column(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp)) {
			Box(Modifier.padding(end = 36.dp)) {
				PageHeader(stringResource(SharedRes.string.source_add_many), state) {
					TonalButton(filterText(filter), vectorResource(SharedRes.drawable.ic_language), {
						state.panel = Panel.CatalogueFilter(model)
					})
				}
			}
			val catalogue = content ?: return@Column
			Row(
				Modifier.fillMaxWidth().padding(top = 28.dp, end = 36.dp, bottom = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(28.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(
					workingCountText(catalogue.workingCount, filter.locale),
					Modifier.weight(1f),
					style = MaterialTheme.typography.headlineLarge,
				)
				SearchField(
					query = page.query,
					placeholder = stringResource(SharedRes.string.catalogue_find),
					requests = state.searchRequests,
					onQueryChange = { page.query = it },
					onFocusChange = { state.isSearchFocused = it },
					modifier = Modifier.width(320.dp),
				)
			}
			Box {
				LazyVerticalGrid(
					columns = GridCells.Adaptive(280.dp),
					modifier = Modifier.fillMaxSize(),
					state = grid,
					contentPadding = PaddingValues(end = 36.dp, bottom = 28.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					catalogSections(catalogue, filter, isSearch = page.query.isNotBlank(), listener)
				}
				VerticalScrollbar(
					rememberScrollbarAdapter(grid),
					Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 8.dp, bottom = 16.dp),
				)
			}
		}
		Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) { Messages(model.onActionDone, model.onError) }
	}
}

@Composable
private fun filterText(filter: SourcesCatalogFilter): String {
	val language = filter.locale?.toLocale().languageName()
	val kinds = filter.types.size
	return if (kinds == 0) language else pluralStringResource(Res.plurals.catalogue_filter, kinds, kinds, language)
}

private class CatalogueActions(
	private val model: SourcesCatalogViewModel,
	private val state: WindowState,
) : CatalogSiteListener {

	override fun onSiteClick(site: CatalogSite) =
		state.openPage(Page.LookInside(model, site, site.versionFor(model.appliedFilter.value.locale)))

	override fun onAddClick(site: CatalogSite) {
		val version = site.versions.singleOrNull()
		if (version == null) onSiteClick(site) else model.setAdded(version.source, !version.isAdded)
	}

	override fun onBrokenShownChange(isShown: Boolean) = model.setBrokenShown(isShown)
}

@Composable
fun BoxScope.CatalogueFilterPanel(model: SourcesCatalogViewModel, state: WindowState) {
	val content by model.content.collectAsState()
	val close = { state.panel = null }
	SidePanel(stringResource(SharedRes.string.catalogue_language_kind), close) {
		Column(
			Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = PanelPadding),
			verticalArrangement = Arrangement.spacedBy(20.dp),
		) {
			CatalogFilterSections(model)
		}
		val count = content?.workingCount ?: 0
		PrimaryButton(
			pluralStringResource(SharedRes.plurals.catalogue_show, count, count),
			close,
			Modifier.fillMaxWidth().padding(horizontal = PanelPadding),
		)
	}
}
