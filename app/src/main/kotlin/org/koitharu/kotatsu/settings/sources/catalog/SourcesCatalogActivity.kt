package org.koitharu.kotatsu.settings.sources.catalog

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.ui.util.ReversibleActionObserver
import org.koitharu.kotatsu.core.util.ext.observeEvent

@AndroidEntryPoint
class SourcesCatalogActivity : ComposeActivity(), CatalogListener {

	private val viewModel by viewModels<SourcesCatalogViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val state by viewModel.content.collectAsStateWithLifecycle()
			val filter by viewModel.appliedFilter.collectAsStateWithLifecycle()
			CatalogScreen(state, filter, settings.isIncognitoModeEnabled, this)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
		viewModel.onActionDone.observeEvent(this, ReversibleActionObserver(snackbarHost))
	}

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onFilterClick() = CatalogFilterSheet.show(supportFragmentManager)

	override fun onSearch(query: String) = viewModel.performSearch(query)

	override fun onSiteClick(site: CatalogSite) {
		router.openList(site.versionFor(viewModel.appliedFilter.value.locale).source, null, null)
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
}
