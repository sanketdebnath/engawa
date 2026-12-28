package io.github.sanketdebnath.engawa.stats.ui.sheet

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import javax.inject.Inject

/** How much of one manga was read, and when. */
@AndroidEntryPoint
class MangaStatsSheet : ComposeSheet() {

	private val viewModel: MangaStatsViewModel by viewModels<MangaStatsHiltViewModel>()

	@Composable
	override fun Content() {
		val stats by viewModel.stats.collectAsStateWithLifecycle()
		SheetScaffold(title = mangaStatsTitle(stats)) {
			MangaStatsContent(stats, viewModel.manga.title)
			ActionRow(
				title = stringResource(R.string.deck_open_full),
				corners = Corners(26.dp),
				onClick = { router.openDetails(viewModel.manga) },
				trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
			)
		}
	}
}

@HiltViewModel
class MangaStatsHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	repository: StatsRepository,
	historyRepository: HistoryRepository,
	settings: AppSettings,
) : MangaStatsViewModel(
	manga = savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga,
	repository = repository,
	historyRepository = historyRepository,
	settings = settings,
)
