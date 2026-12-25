package io.github.sanketdebnath.engawa.download.ui.dialog

data class ChapterSelectOptions(
	val wholeManga: ChaptersSelectMacro.WholeManga,
	val wholeBranch: ChaptersSelectMacro.WholeBranch?,
	val firstChapters: ChaptersSelectMacro.FirstChapters?,
	/** A few chapters from the one being read, or from the first one without history. */
	val nextChapters: ChaptersSelectMacro.UnreadChapters?,
	/** Everything from the chapter being read. Null without history, where it would be the whole manga. */
	val unreadChapters: ChaptersSelectMacro.UnreadChapters?,
)
