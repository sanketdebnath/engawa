package io.github.sanketdebnath.engawa.download.ui.list

import androidx.work.WorkInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import io.github.sanketdebnath.engawa.download.ui.list.chapters.DownloadChapter
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import org.koitharu.kotatsu.parsers.model.Manga
import java.time.Instant
import java.util.UUID

/** The whole saved manga, which may hold more than one download brought. */
data class SavedDownload(val chapters: Int, val bytes: Long)

private val NothingSaved: StateFlow<SavedDownload?> = MutableStateFlow(null)

data class DownloadItemModel(
	val id: UUID,
	val workState: WorkInfo.State,
	val isIndeterminate: Boolean,
	val isPaused: Boolean,
	val manga: Manga?,
	val error: String?,
	val max: Int,
	val progress: Int,
	val eta: Long,
	val isStuck: Boolean,
	val timestamp: Instant,
	val chaptersDownloaded: Int,
	val isExpanded: Boolean,
	val chapters: StateFlow<List<DownloadChapter>?>,
	/** What is on the device after a finished download. */
	val saved: StateFlow<SavedDownload?> = NothingSaved,
	val isWaitingForWifi: Boolean = false,
	val isWaitingForNetwork: Boolean = false,
	/** Set for a stopped download when the storage it writes to is nearly full. */
	val lowSpaceBytes: Long? = null,
) : ListModel, Comparable<DownloadItemModel> {

	val percent: Float
		get() = if (max > 0) progress / max.toFloat() else 0f

	val hasEta: Boolean
		get() = workState == WorkInfo.State.RUNNING && !isPaused && eta > 0L

	val canPause: Boolean
		get() = workState == WorkInfo.State.RUNNING && !isPaused && error == null

	val canResume: Boolean
		get() = workState == WorkInfo.State.RUNNING && isPaused

	override fun compareTo(other: DownloadItemModel): Int {
		return timestamp compareTo other.timestamp
	}

	override fun areItemsTheSame(other: ListModel): Boolean {
		return other is DownloadItemModel && other.id == id
	}
}
