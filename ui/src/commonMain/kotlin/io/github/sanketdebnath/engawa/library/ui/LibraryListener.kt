package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.add_to_favourites
import io.github.sanketdebnath.engawa.ui.resources.download
import io.github.sanketdebnath.engawa.ui.resources.edit
import io.github.sanketdebnath.engawa.ui.resources.fix
import io.github.sanketdebnath.engawa.ui.resources.ic_auto_fix
import io.github.sanketdebnath.engawa.ui.resources.ic_delete
import io.github.sanketdebnath.engawa.ui.resources.ic_download
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import io.github.sanketdebnath.engawa.ui.resources.ic_eye_check
import io.github.sanketdebnath.engawa.ui.resources.ic_heart_outline
import io.github.sanketdebnath.engawa.ui.resources.ic_share
import io.github.sanketdebnath.engawa.ui.resources.mark_as_completed
import io.github.sanketdebnath.engawa.ui.resources.remove
import io.github.sanketdebnath.engawa.ui.resources.share
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.koitharu.kotatsu.parsers.model.MangaChapter

/** [isInBar] puts the action in the bottom bar. The rest go in the overflow menu. */
enum class LibraryAction(
	val icon: DrawableResource,
	val title: StringResource,
	val isInBar: Boolean,
) {

	FAVOURITE(Res.drawable.ic_heart_outline, Res.string.add_to_favourites, true),
	DOWNLOAD(Res.drawable.ic_download, Res.string.download, true),
	MARK_READ(Res.drawable.ic_eye_check, Res.string.mark_as_completed, true),
	SHARE(Res.drawable.ic_share, Res.string.share, true),
	REMOVE(Res.drawable.ic_delete, Res.string.remove, true),
	EDIT(Res.drawable.ic_edit, Res.string.edit, false),
	FIX(Res.drawable.ic_auto_fix, Res.string.fix, false),
}

/** A row in the menu behind the screen title. */
@Immutable
data class LibraryMenuItem(
	val title: String,
	val icon: DrawableResource? = null,
	val isSelected: Boolean = false,
	/** How many things the row leads to, or null to say nothing. */
	val count: Int? = null,
	val onClick: () -> Unit,
)

/** Where the reader stopped in the manga on the current card. */
@Immutable
data class DeckProgress(
	val mangaId: Long,
	val chapter: MangaChapter?,
	val firstChapterId: Long?,
	val page: Int,
	val totalChapters: Int,
	val percent: Float,
) {

	val isCompleted: Boolean
		get() = ReadingProgress.isCompleted(percent)
}

interface HeaderListener {

	fun onSearchClick()

	fun onSettingsClick()

	fun onGridToggle()
}

interface LibraryListener : HeaderListener {

	fun onLoadMore()

	fun onRead(item: MangaListModel, progress: DeckProgress?)

	fun onChapterClick(item: MangaListModel, chapterId: Long)

	fun onOpenDetails(item: MangaListModel)

	fun onFavouriteClick(item: MangaListModel)

	fun onDownloadClick(item: MangaListModel)

	fun onFilterClick(option: ListFilterOption)

	fun onChipClick(chip: ChipsView.ChipModel) {
		(chip.data as? ListFilterOption)?.let(::onFilterClick)
	}

	fun onEmptyActionClick(state: EmptyState)

	fun onRetryClick(error: Throwable)

	/** The other way out of a failed list, such as opening the website. */
	fun onErrorSecondaryClick(error: Throwable) = Unit

	fun onFooterClick() = Unit

	fun onNoticePrimaryClick()

	fun onNoticeSecondaryClick()

	fun onSelectionAction(action: LibraryAction, items: List<MangaListModel>)

	fun onSelectionModeChanged(isSelecting: Boolean)
}
