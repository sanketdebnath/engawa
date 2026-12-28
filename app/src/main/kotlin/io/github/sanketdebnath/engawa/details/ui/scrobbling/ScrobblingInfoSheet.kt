package io.github.sanketdebnath.engawa.details.ui.scrobbling

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.details.ui.DetailsHiltViewModel
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.titleResId

/** Status and score of the open manga on one tracking website. */
@AndroidEntryPoint
class ScrobblingInfoSheet : ComposeSheet() {

	private val viewModel by activityViewModels<DetailsHiltViewModel>()
	private val chapterViewModel by activityViewModels<TrackingChapterViewModel>()
	private var scrobblerIndex: Int = -1

	/** What was just chosen. The website answers later, and a second choice must not undo the first one. */
	private var pending by mutableStateOf<ScrobblingInfo?>(null)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		scrobblerIndex = requireArguments().getInt(AppRouter.KEY_INDEX, scrobblerIndex)
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.scrobblingInfo.observe(viewLifecycleOwner) { list ->
			pending = null
			if (list.getOrNull(scrobblerIndex) == null) {
				dismissAllowingStateLoss()
			}
		}
		viewModel.onError.observeEvent(viewLifecycleOwner, ::onError)
		chapterViewModel.onError.observeEvent(viewLifecycleOwner, ::onError)
	}

	private fun onError(e: Throwable) {
		pending = null
		Toast.makeText(context ?: return, e.getDisplayMessage(resources), Toast.LENGTH_SHORT).show()
	}

	@Composable
	override fun Content() {
		val list by viewModel.scrobblingInfo.collectAsStateWithLifecycle()
		val details by viewModel.mangaDetails.collectAsStateWithLifecycle()
		val branch by viewModel.selectedBranch.collectAsStateWithLifecycle()
		val pendingChapters by chapterViewModel.pending.collectAsStateWithLifecycle()
		val shown = pending ?: list.getOrNull(scrobblerIndex) ?: return
		val info = pendingChapters[shown.scrobbler]?.let { shown.copy(chapter = it.chapter) } ?: shown
		// The count of the source in the app. The website may count differently, so it limits nothing
		val total = details?.chapters?.get(branch)?.size
		SheetScaffold(
			title = stringResource(info.scrobbler.titleResId),
			footer = {
				Row(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					TonalButton(
						title = stringResource(R.string.sheet_track_website),
						onClick = { openWebsite(info) },
					)
					PrimaryButton(stringResource(R.string.done), ::dismiss, Modifier.weight(1f))
				}
			},
		) {
			TrackedChapter(info.chapter, total?.takeIf { it >= info.chapter }) { chapter ->
				chapterViewModel.setChapter(info, chapter)
			}
			StatusChoice(info.status) { update(info.copy(status = it)) }
			ScoreChoice(info.rating.toScore()) { update(info.copy(rating = it.toRating())) }
			TrackedEntry(info, onCoverClick = { router.openImage(info.coverUrl, source = null) })
			TrackingActions(
				onSwitchClick = { switchEntry(info) },
				onRemoveClick = {
					viewModel.unregisterScrobbling(scrobblerIndex)
					dismiss()
				},
			)
			TrackedDescription(info.description, ::openLink)
		}
	}

	private fun openLink(url: String) {
		if (!router.openExternalBrowser(url)) {
			Snackbar.make(requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun update(info: ScrobblingInfo) {
		pending = info
		viewModel.updateScrobbling(scrobblerIndex, info.rating, info.status)
	}

	private fun openWebsite(info: ScrobblingInfo) {
		val isOpened = info.externalUrl.isHttpUrl() &&
			router.openExternalBrowser(info.externalUrl, getString(R.string.open_in_browser))
		if (!isOpened) {
			Snackbar.make(requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun switchEntry(info: ScrobblingInfo) {
		val manga = viewModel.manga.value ?: return
		activity?.router?.showScrobblingSelectorSheet(manga, info.scrobbler)
		dismiss()
	}
}
