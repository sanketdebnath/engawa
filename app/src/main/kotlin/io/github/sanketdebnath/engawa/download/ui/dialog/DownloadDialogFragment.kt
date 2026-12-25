package io.github.sanketdebnath.engawa.download.ui.dialog

import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentResultListener
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.DownloadFormat
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.joinToStringWithLimit
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.download.ui.worker.anchorAboveBar

private const val TITLES_LIMIT = 120

/** Chooses which chapters of one or more manga to download, and where to. */
@AndroidEntryPoint
class DownloadDialogFragment : ComposeSheet() {

	private val viewModel by viewModels<DownloadDialogViewModel>()

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onScheduled.observeEvent(viewLifecycleOwner, ::onDownloadScheduled)
		viewModel.onError.observeEvent(viewLifecycleOwner, ::onError)
	}

	@Composable
	override fun Content() {
		var pickedChoice by rememberSaveable { mutableStateOf<DownloadChoice?>(null) }
		var isStartingNow by rememberSaveable { mutableStateOf(true) }
		var chosenFormat by rememberSaveable { mutableStateOf<DownloadFormat?>(null) }
		// The destinations are listed again after the process was stopped, so the choice is kept as a path
		var chosenPath by rememberSaveable { mutableStateOf<String?>(null) }

		val options by viewModel.chaptersSelectOptions.collectAsStateWithLifecycle()
		val isOptionsLoading by viewModel.isOptionsLoading.collectAsStateWithLifecycle()
		val isScheduling by viewModel.isLoading.collectAsStateWithLifecycle()
		val loadedManga by viewModel.loadedManga.collectAsStateWithLifecycle()
		val chapterSize by viewModel.chapterSize.collectAsStateWithLifecycle()
		val defaultFormat by viewModel.defaultFormat.collectAsStateWithLifecycle()
		val destinations by viewModel.availableDestinations.collectAsStateWithLifecycle()

		val counts = remember(options, loadedManga) { options.counts(loadedManga) }
		val choice = pickedChoice ?: defaultChoice(counts)
		val macro = options.macroOf(choice)
		val count = counts[choice] ?: 0
		val isSingle = viewModel.manga.size == 1
		val chapters = loadedManga.singleOrNull()?.chapters.orEmpty()
		val size = chapterSize?.takeIf { count > 0 }?.let {
			FileSize.BYTES.format(requireContext(), it * count)
		}
		val format = chosenFormat ?: defaultFormat
		val destination = destinations.find { it.pathKey == chosenPath } ?: destinations.find { it.isChecked }
		val chosen = remember(macro, chapters) {
			if (macro == null || chapters.isEmpty()) {
				null
			} else {
				ChosenChapters(chapters, macro.getChaptersIds(viewModel.manga.first().id, chapters))
			}
		}
		val titles = remember(viewModel) {
			if (isSingle) {
				null
			} else {
				viewModel.manga.joinToStringWithLimit(requireContext(), TITLES_LIMIT) { it.title }
			}
		}
		SheetScaffold(
			title = stringResource(R.string.download),
			footer = {
				PrimaryButton(
					title = when {
						!isStartingNow -> stringResource(R.string.sheet_download_add)
						size == null -> stringResource(R.string.download)
						else -> stringResource(R.string.download_with_size, size)
					},
					onClick = {
						router.askForDownloadOverMeteredNetwork { isMeteredAllowed ->
							viewModel.confirm(
								startNow = isStartingNow,
								chaptersMacro = macro ?: return@askForDownloadOverMeteredNetwork,
								format = format,
								destination = destination,
								allowMetered = isMeteredAllowed,
							)
						}
					},
					modifier = Modifier.fillMaxWidth(),
					icon = R.drawable.ic_download,
					// An early tap would otherwise download something other than what the sheet shows later
					isEnabled = macro != null && !isScheduling && !isOptionsLoading,
				)
			},
		) {
			DownloadSummary(
				titles = titles,
				count = count,
				chosen = chosen,
				size = size,
				isLoading = isOptionsLoading,
			)
			DownloadChoices(counts, choice, isCounted = isSingle, onChoose = { pickedChoice = it })
			DownloadOptions(
				options = options,
				choice = choice,
				destinations = destinations,
				destination = destination,
				format = format,
				isStartingNow = isStartingNow,
				actions = DownloadOptionActions(
					onChoose = { pickedChoice = it },
					onNextCount = viewModel::setNextChaptersCount,
					onFirstCount = viewModel::setFirstChaptersCount,
					onBranch = viewModel::setSelectedBranch,
					onDestination = { chosenPath = it.pathKey },
					onFormat = { chosenFormat = it },
					onStartingNow = { isStartingNow = it },
				),
			)
		}
	}

	private fun onError(e: Throwable) {
		(context ?: return).showDialog(
			title = getString(R.string.error),
			message = e.getDisplayMessage(resources),
			actions = listOf(DialogAction(getString(R.string.close))),
		)
		dismiss()
	}

	private fun onDownloadScheduled(isStarted: Boolean) {
		val bundle = Bundle(1)
		bundle.putBoolean(ARG_STARTED, isStarted)
		setFragmentResult(RESULT_KEY, bundle)
		dismiss()
	}

	private class SnackbarResultListener(
		private val host: View,
	) : FragmentResultListener {

		override fun onFragmentResult(requestKey: String, result: Bundle) {
			val isStarted = result.getBoolean(ARG_STARTED, true)
			val snackbar = Snackbar.make(
				host,
				if (isStarted) R.string.download_started else R.string.download_added,
				Snackbar.LENGTH_LONG,
			)
			snackbar.anchorAboveBar(host)
			val router = AppRouter.from(host)
			if (router != null) {
				snackbar.setAction(R.string.details) { router.openDownloads() }
			}
			snackbar.show()
		}
	}

	companion object {

		private const val RESULT_KEY = "DOWNLOAD_STARTED"
		private const val ARG_STARTED = "started"

		fun registerCallback(
			fm: FragmentManager,
			lifecycleOwner: LifecycleOwner,
			snackbarHost: View
		) = fm.setFragmentResultListener(RESULT_KEY, lifecycleOwner, SnackbarResultListener(snackbarHost))

		fun unregisterCallback(fm: FragmentManager) = fm.clearFragmentResultListener(RESULT_KEY)
	}
}
