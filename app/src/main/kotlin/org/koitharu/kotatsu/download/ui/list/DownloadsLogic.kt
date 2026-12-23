package org.koitharu.kotatsu.download.ui.list

import androidx.work.WorkInfo

internal data class DownloadButtons(
	val pause: Boolean = false,
	val resume: Boolean = false,
	val skip: Boolean = false,
	val cancel: Boolean = false,
)

/** What one download offers. Skipping only makes sense when an error paused it. */
internal fun downloadButtons(item: DownloadItemModel): DownloadButtons = when (item.workState) {
	WorkInfo.State.ENQUEUED,
	WorkInfo.State.BLOCKED -> DownloadButtons(cancel = true)

	WorkInfo.State.RUNNING -> DownloadButtons(
		pause = item.canPause,
		resume = item.isPaused,
		skip = item.isPaused && item.error != null,
		cancel = true,
	)

	WorkInfo.State.SUCCEEDED,
	WorkInfo.State.FAILED,
	WorkInfo.State.CANCELLED -> DownloadButtons()
}

/** An action is offered only if it applies to every selected download. */
internal fun selectionButtons(selected: List<DownloadItemModel>) = DownloadButtons(
	pause = selected.all { it.canPause },
	resume = selected.all { it.canResume },
	cancel = selected.none { it.workState.isFinished },
)

internal fun canRemove(selected: List<DownloadItemModel>) = selected.all { it.workState.isFinished }

internal val DownloadItemModel.selectionId: Long
	get() = id.mostSignificantBits
