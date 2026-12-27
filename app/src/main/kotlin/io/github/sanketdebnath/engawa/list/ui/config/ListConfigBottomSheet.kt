package io.github.sanketdebnath.engawa.list.ui.config

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import javax.inject.Inject

@AndroidEntryPoint
class ListConfigBottomSheet : ComposeSheet() {

	private val viewModel by viewModels<ListConfigHiltViewModel>()

	@Composable
	override fun Content() = SheetScaffold(title = stringResource(R.string.browse_show_as)) {
		ListConfigContent(viewModel)
	}
}

@HiltViewModel
class ListConfigHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	settings: AppSettings,
	favouritesRepository: FavouritesRepository,
) : ListConfigViewModel(savedStateHandle.require(AppRouter.KEY_LIST_SECTION), settings, favouritesRepository)
