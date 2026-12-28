package io.github.sanketdebnath.engawa.details.ui

import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.model.MangaBranch
import io.github.sanketdebnath.engawa.details.ui.pager.SheetTab
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel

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
