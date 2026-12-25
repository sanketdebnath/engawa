package io.github.sanketdebnath.engawa.library.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel

/** [isInBar] puts the action in the bottom bar. The rest go in the overflow menu. */
enum class LibraryAction(
	@DrawableRes val icon: Int,
	@StringRes val title: Int,
	val isInBar: Boolean,
) {

	FAVOURITE(R.drawable.ic_heart_outline, R.string.add_to_favourites, true),
	DOWNLOAD(R.drawable.ic_download, R.string.download, true),
	MARK_READ(R.drawable.ic_eye_check, R.string.mark_as_completed, true),
	SHARE(R.drawable.ic_share, R.string.share, true),
	REMOVE(R.drawable.ic_delete, R.string.remove, true),
	EDIT(R.drawable.ic_edit, R.string.edit, false),
	FIX(R.drawable.ic_auto_fix, R.string.fix, false),
}

/** A row in the menu behind the screen title. */
@Immutable
data class LibraryMenuItem(
	val title: String,
	@DrawableRes val icon: Int = 0,
	val isSelected: Boolean = false,
	/** How many things the row leads to, or null to say nothing. */
	val count: Int? = null,
	val onClick: () -> Unit,
)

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
