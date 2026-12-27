package io.github.sanketdebnath.engawa.scrobbling.common.ui.selector

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.details.ui.dialog.SheetSearchField
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.list.ui.model.LoadingFooter
import io.github.sanketdebnath.engawa.scrobbling.common.domain.ScrobblerAuthRequiredException
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerManga
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.iconResId
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.titleResId
import io.github.sanketdebnath.engawa.scrobbling.common.ui.selector.model.ScrobblerHint

private const val MIN_QUERY_LENGTH = 3

/** Finds the entry of a tracking website that belongs to a manga, and links the two. */
@AndroidEntryPoint
class ScrobblingSelectorSheet : ComposeSheet() {

	private val viewModel by viewModels<ScrobblingSelectorViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		if (savedInstanceState == null) {
			val serviceId = arguments?.getInt(AppRouter.KEY_ID, -1) ?: -1
			val index = viewModel.availableScrobblers.indexOfFirst { it.scrobblerService.id == serviceId }
			viewModel.setScrobblerIndex(index)
		}
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, ::onError)
		viewModel.onClose.observeEvent(viewLifecycleOwner) { dismiss() }
	}

	@Composable
	override fun Content() {
		val content by viewModel.content.collectAsStateWithLifecycle()
		val isSaving by viewModel.isLoading.collectAsStateWithLifecycle()
		val serviceIndex by viewModel.selectedScrobblerIndex.collectAsStateWithLifecycle()
		val linkedId by viewModel.selectedItemId.collectAsStateWithLifecycle()
		val matches = remember(content) { content.filterIsInstance<ScrobblerManga>() }
		val hint = remember(content) { content.firstNotNullOfOrNull { it as? ScrobblerHint } }
		var query by rememberSaveable { mutableStateOf("") }
		var current by remember { mutableStateOf<ScrobblerManga?>(null) }
		LaunchedEffect(matches.isEmpty()) {
			if (matches.isEmpty()) {
				current = null
			}
		}
		SheetScaffold(
			title = stringResource(R.string.sheet_track_pick_title),
			footer = {
				PrimaryButton(
					title = stringResource(R.string.sheet_track_pick),
					onClick = {
						current?.let {
							viewModel.selectItem(it.id)
							viewModel.onDoneClick()
						}
					},
					modifier = Modifier.fillMaxWidth(),
					isEnabled = current != null && !isSaving,
				)
			},
		) {
			if (viewModel.availableScrobblers.size > 1) {
				SegmentedRow(
					items = viewModel.availableScrobblers,
					isSelected = { it === viewModel.availableScrobblers.getOrNull(serviceIndex) },
					nameOf = { stringResource(it.scrobblerService.titleResId) },
					onClick = { scrobbler ->
						if (!isSaving) {
							viewModel.setScrobblerIndex(viewModel.availableScrobblers.indexOf(scrobbler))
						}
					},
					iconOf = { painterResource(it.scrobblerService.iconResId) },
				)
			}
			val service = viewModel.availableScrobblers.getOrNull(serviceIndex)?.scrobblerService
			if (service != null && matches.isNotEmpty()) {
				// Further pages load only when swiped towards, so until then there may be more
				val line = if (content.any { it is LoadingFooter }) {
					R.plurals.tracking_matches_so_far
				} else {
					R.plurals.tracking_matches
				}
				Text(
					text = pluralStringResource(line, matches.size, matches.size, stringResource(service.titleResId)),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			when {
				matches.isNotEmpty() -> TrackerMatches(
					matches = matches,
					linkedId = linkedId,
					onCurrentChange = { current = it },
					onReachEnd = viewModel::loadNextPage,
				)

				hint != null -> NoMatches(hint)
				else -> LoadingMark(
					Modifier
						.fillMaxWidth()
						.height(MatchesHeight),
				)
			}
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(stringResource(R.string.tracking_search_label), style = MaterialTheme.typography.labelLarge)
				SheetSearchField(
					query = query,
					hint = viewModel.manga.title,
					clearLabel = stringResource(R.string.clear),
					onQueryChange = { query = it },
					onClear = if (query.isEmpty()) null else ({ query = "" }),
					onSubmit = {
						val text = query.trim()
						if (text.length >= MIN_QUERY_LENGTH && !isSaving) {
							viewModel.search(text)
						}
					},
				)
			}
		}
	}

	@Composable
	private fun NoMatches(hint: ScrobblerHint) {
		val error = hint.error
		Column(
			modifier = Modifier.fillMaxWidth(),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			// Being signed out is no error, and the line below already says what to do
			if (error !is ScrobblerAuthRequiredException) {
				Text(stringResource(hint.textPrimary), style = MaterialTheme.typography.titleMedium)
			}
			Text(
				text = when {
					error != null -> error.getDisplayMessage(LocalResources.current)
					hint.textSecondary != 0 -> stringResource(hint.textSecondary)
					else -> ""
				},
				style = MaterialTheme.typography.bodyLarge,
				textAlign = TextAlign.Center,
			)
			if (error != null) {
				TonalButton(stringResource(hint.actionStringRes), { onRetryClick(error) })
			}
		}
	}

	private fun onRetryClick(error: Throwable) {
		if (!ExceptionResolver.canResolve(error)) {
			viewModel.retry()
			return
		}
		viewLifecycleScope.launch {
			if (exceptionResolver.resolve(error)) {
				viewModel.retry()
			}
		}
	}

	private fun onError(e: Throwable) {
		Toast.makeText(requireContext(), e.getDisplayMessage(resources), Toast.LENGTH_LONG).show()
		if (viewModel.isEmpty) {
			dismissAllowingStateLoss()
		}
	}
}
