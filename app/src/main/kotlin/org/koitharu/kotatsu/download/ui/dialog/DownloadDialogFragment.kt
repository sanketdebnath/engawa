package org.koitharu.kotatsu.download.ui.dialog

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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.DownloadFormat
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.util.ext.findActivity
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.joinToStringWithLimit
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.main.ui.owners.BottomNavOwner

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
		var choice by rememberSaveable { mutableStateOf(DownloadChoice.WHOLE) }
		var isStartingNow by rememberSaveable { mutableStateOf(true) }
		var chosenFormat by rememberSaveable { mutableStateOf<DownloadFormat?>(null) }
		// The destinations are listed again after the process was stopped, so the choice is kept as a path
		var chosenPath by rememberSaveable { mutableStateOf<String?>(null) }

		val options by viewModel.chaptersSelectOptions.collectAsStateWithLifecycle()
		val isOptionsLoading by viewModel.isOptionsLoading.collectAsStateWithLifecycle()
		val isScheduling by viewModel.isLoading.collectAsStateWithLifecycle()
		val chapters by viewModel.chapters.collectAsStateWithLifecycle()
		val defaultFormat by viewModel.defaultFormat.collectAsStateWithLifecycle()
		val destinations by viewModel.availableDestinations.collectAsStateWithLifecycle()

		val macro = options.macroOf(choice)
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
			viewModel.manga.joinToStringWithLimit(requireContext(), TITLES_LIMIT) { it.title }
		}
		SheetScaffold(
			title = stringResource(R.string.download),
			footer = {
				PrimaryButton(
					title = stringResource(if (isStartingNow) R.string.download else R.string.sheet_download_add),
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
					isEnabled = macro != null && !isScheduling,
				)
			},
		) {
			DownloadSummary(
				titles = titles,
				mangaCount = viewModel.manga.size,
				count = chosen?.count ?: options.countOf(choice),
				chosen = chosen,
				isLoading = isOptionsLoading,
			)
			DownloadChoices(options, choice, onChoose = { choice = it })
			DownloadOptions(
				options = options,
				choice = choice,
				destinations = destinations,
				destination = destination,
				format = format,
				isStartingNow = isStartingNow,
				actions = DownloadOptionActions(
					onFirstCount = viewModel::setFirstChaptersCount,
					onUnreadCount = viewModel::setUnreadChaptersCount,
					onBranch = viewModel::setSelectedBranch,
					onDestination = { chosenPath = it.pathKey },
					onFormat = { chosenFormat = it },
					onStartingNow = { isStartingNow = it },
				),
			)
		}
	}

	private fun onError(e: Throwable) {
		MaterialAlertDialogBuilder(context ?: return)
			.setNegativeButton(R.string.close, null)
			.setTitle(R.string.error)
			.setMessage(e.getDisplayMessage(resources))
			.show()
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
			(host.context.findActivity() as? BottomNavOwner)?.let {
				snackbar.anchorView = it.bottomNav
			}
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
