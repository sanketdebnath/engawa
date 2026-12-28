package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.model.HistoryInfo
import io.github.sanketdebnath.engawa.details.ui.model.MangaBranch
import io.github.sanketdebnath.engawa.details.ui.pager.EmptyMangaReason
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.MangaChapter
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo

/** Everything the Details page draws. */
@Immutable
data class DetailsState(
	val details: MangaDetails,
	val isLoading: Boolean,
	val history: HistoryInfo,
	val chapters: List<ChapterListItem>,
	val branches: List<MangaBranch>,
	val emptyReason: EmptyMangaReason?,
	val isReversed: Boolean,
	val isGrid: Boolean,
	val isDownloadedOnly: Boolean,
	val favouriteNames: List<String>,
	val isTrackingAvailable: Boolean,
	val tracking: List<ScrobblingInfo>,
	val tags: List<ChipsView.ChipModel>,
	val localSize: Long,
	val related: List<MangaListModel>,
) {

	val isFinished: Boolean
		get() = history.isFinished

	/** Reading can start before the refresh ends, unless the chapter in progress is not known yet. */
	val isReadEnabled: Boolean
		get() {
			val isWaiting = isLoading && (history.totalChapters <= 0 || history.isChapterMissing)
			return !isWaiting && history.isValid && history.totalChapters > 0
		}

	val currentChapter: MangaChapter?
		get() = history.currentChapter.takeIf { it >= 0 }?.let { index ->
			details.chapters[selectedBranch]?.getOrNull(index)
		}

	val selectedBranch: String?
		get() = if (branches.isEmpty()) details.chapters.keys.firstOrNull() else branches.find { it.isSelected }?.name
}

val HistoryInfo.isFinished: Boolean
	get() = history != null && ReadingProgress.isCompleted(percent)

/** Null until the first details are known. */
@Composable
fun collectDetailsState(viewModel: DetailsViewModel): DetailsState? {
	val details by viewModel.mangaDetails.collectAsState()
	val isLoading by viewModel.isLoading.collectAsState()
	val history by viewModel.historyInfo.collectAsState()
	val chapters by viewModel.chapters.collectAsState()
	val branches by viewModel.branches.collectAsState()
	val emptyReason by viewModel.emptyReason.collectAsState()
	val isReversed by viewModel.isChaptersReversed.collectAsState()
	val isGrid by viewModel.isChaptersInGridView.collectAsState()
	val isDownloadedOnly by viewModel.isDownloadedOnly.collectAsState()
	val categories by viewModel.favouriteCategories.collectAsState()
	val tracking by viewModel.scrobblingInfo.collectAsState()
	val tags by viewModel.tags.collectAsState()
	val localSize by viewModel.localSize.collectAsState()
	val related by viewModel.relatedManga.collectAsState()
	return DetailsState(
		details = details ?: return null,
		isLoading = isLoading,
		history = history,
		chapters = chapters,
		branches = branches,
		emptyReason = emptyReason,
		isReversed = isReversed,
		isGrid = isGrid,
		isDownloadedOnly = isDownloadedOnly,
		favouriteNames = categories.map { it.title },
		isTrackingAvailable = viewModel.isScrobblingAvailable,
		tracking = tracking,
		tags = tags,
		localSize = localSize,
		related = related,
	)
}

/** The chapters of a manga in reading order, split into what is left and what is behind the reader. */
data class ChapterGroups(
	val unread: List<ChapterListItem>,
	val read: List<ChapterListItem>,
) {

	/** Read chapters fold away while there is something left to read. */
	fun shown(isReadShown: Boolean, isReversed: Boolean): List<ChapterListItem> = when {
		unread.isEmpty() -> read
		!isReadShown -> unread
		// The chapter behind the reader comes first, whichever way the list runs
		else -> unread + if (isReversed) read else read.asReversed()
	}
}

/** A finished manga has nothing left to read, although its last chapter still counts as the current one. */
fun List<ChapterListItem>.toChapterGroups(isFinished: Boolean): ChapterGroups {
	val (unread, read) = partition { it.isUnread && !isFinished }
	return ChapterGroups(unread, read)
}
