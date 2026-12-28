package io.github.sanketdebnath.engawa.favourites.ui.categories.edit

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen
import javax.inject.Inject

@AndroidEntryPoint
class FavouritesCategoryEditActivity : ComposeActivity() {

	private val viewModel by viewModels<FavouritesCategoryEditHiltViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		// Without this the window pans, and the keyboard size does not reach the screen on older versions
		@Suppress("DEPRECATION")
		window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
		setScreen {
			val category by viewModel.category.collectAsStateWithLifecycle()
			SourceScreen(
				title = category?.title ?: stringResource(R.string.create_category),
				onBack = { finishAfterTransition() },
			) {
				CategoryEditContent(
					viewModel = viewModel,
					sidePadding = 20.dp,
					onDone = { finishAfterTransition() },
					modifier = Modifier.weight(1f),
					// Includes the keyboard, so that it never covers the buttons
					buttonsModifier = Modifier
						.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
				)
			}
		}
	}

	companion object {

		const val NO_ID = -1L
	}
}

@HiltViewModel
class FavouritesCategoryEditHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	repository: FavouritesRepository,
	settings: AppSettings,
) : FavouritesCategoryEditViewModel(
	categoryId = savedStateHandle.get<Long>(AppRouter.KEY_ID)
		?.takeIf { it != FavouritesCategoryEditActivity.NO_ID },
	repository = repository,
	settings = settings,
)
