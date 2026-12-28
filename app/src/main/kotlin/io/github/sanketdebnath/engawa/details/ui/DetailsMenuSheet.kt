package io.github.sanketdebnath.engawa.details.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl

private const val COLUMNS = 3

enum class DetailsAction(@StringRes val title: Int, @DrawableRes val icon: Int) {

	INCOGNITO(R.string.details_read_incognito, R.drawable.ic_incognito),
	DOWNLOAD(R.string.download, R.drawable.ic_download),
	CATEGORIES(R.string.categories, R.drawable.ic_heart_outline),
	SHARE(R.string.share, R.drawable.ic_share),
	RELATED(R.string.details_more_like_this, R.drawable.ic_suggestion),
	SEARCH(R.string.details_same_title, R.drawable.ic_search),
	MOVE(R.string.details_move_source, R.drawable.ic_replace),
	STATISTICS(R.string.statistics, R.drawable.ic_timelapse),
	EDIT(R.string.edit, R.drawable.ic_edit),
	FILES(R.string.details_files, R.drawable.ic_folder_file),
	WEBSITE(R.string.details_website, R.drawable.ic_web),
	ONLINE(R.string.online_variant, R.drawable.ic_language),
	HOME_SCREEN(R.string.details_home_screen, R.drawable.ic_shortcut),
	TRACKING(R.string.tracking, R.drawable.ic_sync),
	FORGET(R.string.details_forget, R.drawable.ic_history),
	DELETE(R.string.details_delete_files, R.drawable.ic_delete),
}

/** Everything that can be done with the open manga. [DetailsActivity] carries the choice out. */
@AndroidEntryPoint
class DetailsMenuSheet : ComposeSheet() {

	private val viewModel by activityViewModels<DetailsHiltViewModel>()

	@Composable
	override fun Content() {
		val manga by viewModel.manga.collectAsStateWithLifecycle()
		SheetScaffold(title = manga?.title) {
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				for (row in availableActions().chunked(COLUMNS)) {
					Row(
						modifier = Modifier.height(IntrinsicSize.Max),
						horizontalArrangement = Arrangement.spacedBy(6.dp),
					) {
						for (action in row) {
							ActionTile(
								title = stringResource(action.title),
								icon = action.icon,
								onClick = { onActionClick(action) },
								modifier = Modifier
									.weight(1f)
									.fillMaxHeight(),
							)
						}
						repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
					}
				}
			}
		}
	}

	@Composable
	private fun availableActions(): List<DetailsAction> {
		val details by viewModel.mangaDetails.collectAsStateWithLifecycle()
		val history by viewModel.historyInfo.collectAsStateWithLifecycle()
		val hasStats by viewModel.isStatsAvailable.collectAsStateWithLifecycle()
		val remoteManga by viewModel.remoteManga.collectAsStateWithLifecycle()
		val manga = details?.toManga() ?: return emptyList()
		return DetailsAction.entries.filter { action ->
			when (action) {
				DetailsAction.INCOGNITO -> !history.isIncognitoMode && history.totalChapters > 0
				DetailsAction.DOWNLOAD, DetailsAction.MOVE -> !manga.isLocal
				DetailsAction.SHARE -> AppRouter.isShareSupported(manga)
				DetailsAction.STATISTICS -> hasStats
				DetailsAction.FILES, DetailsAction.DELETE -> details?.local != null
				DetailsAction.WEBSITE -> manga.publicUrl.isHttpUrl()
				DetailsAction.ONLINE -> remoteManga != null
				DetailsAction.HOME_SCREEN -> ShortcutManagerCompat.isRequestPinShortcutSupported(requireContext())
				DetailsAction.TRACKING -> viewModel.isScrobblingAvailable
				DetailsAction.FORGET -> history.history != null
				DetailsAction.CATEGORIES,
				DetailsAction.RELATED,
				DetailsAction.SEARCH,
				DetailsAction.EDIT -> true
			}
		}
	}

	private fun onActionClick(action: DetailsAction) {
		(activity as? DetailsActivity)?.onMenuAction(action)
		dismiss()
	}

	companion object {

		private const val TAG = "details_menu"

		fun show(fragmentManager: FragmentManager) {
			if (!fragmentManager.isStateSaved && fragmentManager.findFragmentByTag(TAG) == null) {
				DetailsMenuSheet().show(fragmentManager, TAG)
			}
		}
	}
}
