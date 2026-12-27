package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.model.HistoryInfo
import io.github.sanketdebnath.engawa.details.ui.model.MangaBranch
import io.github.sanketdebnath.engawa.details.ui.pager.EmptyMangaReason
import io.github.sanketdebnath.engawa.details.ui.pager.SheetTab
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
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

	private val selectedBranch: String?
		get() = if (branches.isEmpty()) details.chapters.keys.firstOrNull() else branches.find { it.isSelected }?.name
}

val HistoryInfo.isFinished: Boolean
	get() = history != null && ReadingProgress.isCompleted(percent)

/** Null until the first details are known. */
@Composable
fun collectDetailsState(viewModel: DetailsViewModel): DetailsState? {
	val details by viewModel.mangaDetails.collectAsStateWithLifecycle()
	val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
	val history by viewModel.historyInfo.collectAsStateWithLifecycle()
	val chapters by viewModel.chapters.collectAsStateWithLifecycle()
	val branches by viewModel.branches.collectAsStateWithLifecycle()
	val emptyReason by viewModel.emptyReason.collectAsStateWithLifecycle()
	val isReversed by viewModel.isChaptersReversed.collectAsStateWithLifecycle()
	val isGrid by viewModel.isChaptersInGridView.collectAsStateWithLifecycle()
	val isDownloadedOnly by viewModel.isDownloadedOnly.collectAsStateWithLifecycle()
	val categories by viewModel.favouriteCategories.collectAsStateWithLifecycle()
	val tracking by viewModel.scrobblingInfo.collectAsStateWithLifecycle()
	val tags by viewModel.tags.collectAsStateWithLifecycle()
	val localSize by viewModel.localSize.collectAsStateWithLifecycle()
	val related by viewModel.relatedManga.collectAsStateWithLifecycle()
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

interface DetailsListener {

	fun onBack()

	fun onMenuClick()

	fun onRefresh()

	fun onCoverClick()

	fun onTitleClick()

	fun onAuthorClick(author: String)

	fun onSourceClick()

	fun onTagClick(tag: ChipsView.ChipModel)

	fun onLinkClick(url: String)

	fun onFavouriteClick()

	fun onTrackingClick(index: Int?)

	fun onLocalFilesClick()

	fun onReadClick()

	fun onReadIncognitoClick()

	fun onForgetClick()

	fun onDownloadClick()

	fun onChapterClick(chapter: ChapterListItem)

	fun onChapterLongClick(chapter: ChapterListItem)

	fun onChapterSearch(query: String)

	fun onPagesClick()

	fun onSelectChaptersClick()

	fun onThumbClick(row: ThumbRow)

	fun onSelectThumbs(tab: SheetTab)

	fun onBranchClick(branch: MangaBranch)

	fun onReversedChange(isReversed: Boolean)

	fun onGridChange(isGrid: Boolean)

	fun onDownloadedOnlyChange(isDownloadedOnly: Boolean)

	fun onRelatedClick(item: MangaListModel)

	fun onAllRelatedClick()
}
