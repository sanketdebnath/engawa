package io.github.sanketdebnath.engawa.favourites.ui.categories.select

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.sheetScroll
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.joinToStringWithLimit
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import javax.inject.Inject

private const val TITLES_LIMIT = 92

/** Puts one or more manga in favourite categories, and takes them out again. */
@AndroidEntryPoint
class FavoriteDialog : ComposeSheet() {

	private val viewModel by viewModels<FavoriteDialogHiltViewModel>()

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, ::onError)
	}

	@Composable
	override fun Content() {
		val categories by viewModel.categories.collectAsStateWithLifecycle()
		val titles = remember(viewModel) {
			viewModel.manga.joinToStringWithLimit(requireContext(), TITLES_LIMIT) { it.title }
		}
		SheetScaffold(
			title = stringResource(R.string.sheet_keep_title),
			isScrollable = false,
			footer = {
				Row(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					TonalButton(stringResource(R.string.manage), router::openFavoriteCategories)
					PrimaryButton(stringResource(R.string.done), ::dismiss, Modifier.weight(1f))
				}
			},
		) {
			when (val items = categories) {
				null -> LoadingMark(
					Modifier
						.fillMaxWidth()
						.height(176.dp),
				)

				else -> KeepInGrid(
					manga = viewModel.manga,
					titles = titles,
					categories = items,
					onCategoryClick = { item ->
						// Taking part of the selection out would be a surprise, so a partial choice completes first
						viewModel.setChecked(item.category.id, item.state != ToggleableState.On)
					},
					onCreateClick = router::openFavoriteCategoryCreate,
					modifier = Modifier.sheetScroll(),
				)
			}
		}
	}

	private fun onError(e: Throwable) {
		Toast.makeText(context ?: return, e.getDisplayMessage(resources), Toast.LENGTH_SHORT).show()
	}
}

@HiltViewModel
class FavoriteDialogHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	favouritesRepository: FavouritesRepository,
	settings: AppSettings,
) : FavoriteDialogViewModel(
	manga = savedStateHandle.require<List<ParcelableManga>>(AppRouter.KEY_MANGA_LIST).map { it.manga },
	favouritesRepository = favouritesRepository,
	settings = settings,
)
