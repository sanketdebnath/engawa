package io.github.sanketdebnath.engawa.settings.sources.catalog

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent

@AndroidEntryPoint
class SourcesCatalogActivity : ComposeActivity(), CatalogListener, SourcePreviewListener {

	private val viewModel by viewModels<SourcesCatalogHiltViewModel>()
	private val previewViewModel by viewModels<SourcePreviewViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen { Screen() }
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
		viewModel.onActionDone.observeEvent(this, ReversibleActionObserver(snackbarHost))
	}

	@Composable
	private fun Screen() {
		val state by viewModel.content.collectAsStateWithLifecycle()
		val previewedId by previewViewModel.siteId.collectAsStateWithLifecycle()
		val site = previewedId?.let { id ->
			state?.sections?.firstNotNullOfOrNull { section -> section.sites.find { it.id == id } }
		}
		// Coming back from a preview finds the list where it was left
		val listState = rememberSaveableStateHolder()
		if (site != null) {
			val versionId by previewViewModel.versionName.collectAsStateWithLifecycle()
			val preview by previewViewModel.preview.collectAsStateWithLifecycle()
			SourcePreviewScreen(
				site = site,
				version = site.versions.find { it.source.name == versionId } ?: site.versions.first(),
				preview = preview,
				canAdd = state?.canChange == true && site.versions.none { it.source.isBroken },
				listener = this,
			)
		} else {
			listState.SaveableStateProvider(KEY_CATALOG) {
				val filter by viewModel.appliedFilter.collectAsStateWithLifecycle()
				CatalogScreen(state, filter, settings.isIncognitoModeEnabled, this)
			}
		}
	}

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onFilterClick() = CatalogFilterSheet.show(supportFragmentManager)

	override fun onSearch(query: String) = viewModel.performSearch(query)

	override fun onSiteClick(site: CatalogSite) {
		previewViewModel.open(site, site.versionFor(viewModel.appliedFilter.value.locale))
	}

	override fun onAddClick(site: CatalogSite) {
		val version = site.versions.singleOrNull()
		if (version != null) {
			viewModel.setAdded(version.source, !version.isAdded)
		} else {
			SiteLanguagesSheet.show(supportFragmentManager, site.id)
		}
	}

	override fun onBrokenShownChange(isShown: Boolean) = viewModel.setBrokenShown(isShown)

	override fun onPreviewClose() = previewViewModel.close()

	override fun onVersionClick(version: CatalogSource) = previewViewModel.choose(version)

	override fun onBrowseClick(version: CatalogSource) = router.openList(version.source, null, null)

	override fun onWebsiteClick(version: CatalogSource) {
		val url = previewViewModel.websiteOf(version.source) ?: return
		router.openBrowser(url, version.source, version.source.title)
	}

	override fun onAddVersionClick(version: CatalogSource) = viewModel.setAdded(version.source, true)

	private companion object {

		const val KEY_CATALOG = "catalog"
	}
}
