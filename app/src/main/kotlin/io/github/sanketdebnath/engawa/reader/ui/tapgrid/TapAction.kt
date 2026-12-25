package io.github.sanketdebnath.engawa.reader.ui.tapgrid

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R

enum class TapAction(
	@StringRes val nameStringResId: Int,
) {

	PAGE_NEXT(R.string.next_page),
	PAGE_PREV(R.string.prev_page),
	CHAPTER_NEXT(R.string.next_chapter),
	CHAPTER_PREV(R.string.prev_chapter),
	TOGGLE_UI(R.string.toggle_ui),
	SHOW_MENU(R.string.show_menu),
}
