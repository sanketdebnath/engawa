package io.github.sanketdebnath.engawa.filter.ui.tags

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.withCreationCallback
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.chooseNext
import javax.inject.Inject

@AndroidEntryPoint
class TagsCatalogSheet : ComposeSheet() {

	@Inject
	lateinit var settings: AppSettings

	private val viewModel by viewModels<TagsCatalogViewModel>(
		extrasProducer = {
			defaultViewModelCreationExtras.withCreationCallback<TagsCatalogViewModel.Factory> { factory ->
				factory.create(filter = FilterCoordinator.require(this))
			}
		},
	)

	override val isPageOnTablets = true

	override fun onStart() {
		super.onStart()
		// It is a full page with a way back, and dragging it would fight with the list inside
		setExpanded(isExpanded = true, isLocked = true)
	}

	@Composable
	override fun Content() {
		val filter = viewModel.filter
		val catalog by viewModel.content.collectAsStateWithLifecycle()
		val snapshot by remember { filter.observe() }.collectAsStateWithLifecycle(filter.snapshot())
		var query by rememberSaveable { mutableStateOf("") }
		LaunchedEffect(query) { viewModel.searchQuery.value = query }
		TagsCatalogScreen(
			isFullWindow = isFullWindow,
			catalog = catalog,
			covers = viewModel.covers.collectAsStateWithLifecycle().value,
			selection = snapshot.listFilter,
			canExclude = filter.capabilities.isTagsExclusionSupported,
			query = query,
			isIncognito = settings.isIncognitoModeEnabled(filter.mangaSource.isNsfw()),
			onQueryChange = { query = it },
			onTagClick = filter::chooseNext,
			onClose = ::dismiss,
		)
	}
}
