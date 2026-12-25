package io.github.sanketdebnath.engawa.download.ui.list

import androidx.work.WorkInfo

internal data class DownloadButtons(
	val pause: Boolean = false,
	val resume: Boolean = false,
	val skip: Boolean = false,
	val cancel: Boolean = false,
)

/** The parts of the list, in the order they are shown. */
internal enum class DownloadGroup { ACTIVE, UP_NEXT, STOPPED, READY, CANCELLED }

internal val DownloadItemModel.group: DownloadGroup
	get() = when (workState) {
		WorkInfo.State.RUNNING -> when {
			// An error pauses a download, which is different from one the user has put aside
			error != null -> DownloadGroup.STOPPED
			isPaused -> DownloadGroup.UP_NEXT
			else -> DownloadGroup.ACTIVE
		}

		WorkInfo.State.ENQUEUED,
		WorkInfo.State.BLOCKED -> DownloadGroup.UP_NEXT

		WorkInfo.State.FAILED -> DownloadGroup.STOPPED
		WorkInfo.State.SUCCEEDED -> DownloadGroup.READY
		WorkInfo.State.CANCELLED -> DownloadGroup.CANCELLED
	}

/** Where a running download is. [chapter] counts from 0 among the chosen ones, [page] from 1. */
internal data class DownloadPosition(val chapter: Int, val page: Int, val pages: Int)

/**
 * Reads the position back from the progress of the worker, which reports the pages of the current
 * chapter times the number of chapters as [max].
 *
 * @return null when the numbers do not fit the [chapters], for example before they are loaded
 */
internal fun downloadPosition(max: Int, progress: Int, chapters: Int): DownloadPosition? {
	if (chapters <= 0 || max <= 0 || max % chapters != 0 || progress !in 1..max) {
		return null
	}
	val pages = max / chapters
	return DownloadPosition(
		chapter = (progress - 1) / pages,
		page = (progress - 1) % pages + 1,
		pages = pages,
	)
}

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
