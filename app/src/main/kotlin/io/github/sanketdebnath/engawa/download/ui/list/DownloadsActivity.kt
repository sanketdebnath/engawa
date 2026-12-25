package io.github.sanketdebnath.engawa.download.ui.list

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.download.ui.worker.DownloadWorker
import javax.inject.Inject

@AndroidEntryPoint
class DownloadsActivity : ComposeActivity(), DownloadsListener {

	@Inject
	lateinit var scheduler: DownloadWorker.Scheduler

	private val viewModel by viewModels<DownloadsViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val items by viewModel.items.collectAsStateWithLifecycle()
			val hasActiveWorks by viewModel.hasActiveWorks.collectAsStateWithLifecycle()
			val hasPausedWorks by viewModel.hasPausedWorks.collectAsStateWithLifecycle()
			val hasCancellableWorks by viewModel.hasCancellableWorks.collectAsStateWithLifecycle()
			DownloadsScreen(items, hasActiveWorks, hasPausedWorks, hasCancellableWorks, this)
		}
		viewModel.onActionDone.observeEvent(this, ReversibleActionObserver(snackbarHost))
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}

	override fun onClick(item: DownloadItemModel) {
		router.openDetails(item.manga ?: return)
	}

	// Selection lives in the screen, which handles long clicks itself
	override fun onLongClick(item: DownloadItemModel) = Unit

	override fun onExpand(item: DownloadItemModel) = viewModel.expandCollapse(item)

	override fun onCancel(item: DownloadItemModel) = viewModel.cancel(item.id)

	override fun onPause(item: DownloadItemModel) = scheduler.pause(item.id)

	override fun onResume(item: DownloadItemModel) = scheduler.resume(item.id)

	override fun onSkip(item: DownloadItemModel) = scheduler.skip(item.id)

	override fun onSkipAll(item: DownloadItemModel) = scheduler.skipAll(item.id)

	override fun onRead(item: DownloadItemModel) {
		router.openReader(item.manga ?: return)
	}

	// Deleting saved manga is what frees the most, and this list offers it
	override fun onFreeSpace() = router.openList(LocalMangaSource, null, null)

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onSettings() = router.openDownloadsSetting()

	override fun onPauseAll() = viewModel.pauseAll()

	override fun onResumeAll() = viewModel.resumeAll()

	override fun onCancelAll() = viewModel.cancelAll()

	override fun onRemoveCompleted() = viewModel.removeCompleted()

	override fun onPauseSelected(ids: Set<Long>) = viewModel.pause(ids)

	override fun onResumeSelected(ids: Set<Long>) = viewModel.resume(ids)

	override fun onCancelSelected(ids: Set<Long>) = viewModel.cancel(ids)

	override fun onRemoveSelected(ids: Set<Long>) = viewModel.remove(ids)
}
