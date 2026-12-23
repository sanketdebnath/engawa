package org.koitharu.kotatsu.details.ui.scrobbling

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
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.isHttpUrl
import org.koitharu.kotatsu.core.util.ext.observe
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.details.ui.DetailsViewModel
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblingInfo

/** Status and score of the open manga on one tracking website. */
@AndroidEntryPoint
class ScrobblingInfoSheet : ComposeSheet() {

	private val viewModel by activityViewModels<DetailsViewModel>()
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
		viewModel.onError.observeEvent(viewLifecycleOwner) {
			pending = null
			Toast.makeText(binding.root.context, it.getDisplayMessage(resources), Toast.LENGTH_SHORT).show()
		}
	}

	@Composable
	override fun Content() {
		val list by viewModel.scrobblingInfo.collectAsStateWithLifecycle()
		val info = pending ?: list.getOrNull(scrobblerIndex) ?: return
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
						modifier = Modifier.weight(1f),
					)
					PrimaryButton(stringResource(R.string.done), ::dismiss, Modifier.weight(1f))
				}
			},
		) {
			TrackedEntry(info, onCoverClick = { router.openImage(info.coverUrl, source = null) })
			TrackedChapter(info.chapter)
			StatusChoice(info.status) { update(info.copy(status = it)) }
			ScoreChoice(info.rating.toScore()) { update(info.copy(rating = it.toRating())) }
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
