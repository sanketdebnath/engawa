package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.reader.ui.ReaderState

/** The pages on screen, as the reader around them drives them. Positions count all loaded pages in story order. */
interface EngineController {

	fun switchPageBy(delta: Int)

	fun switchPageTo(position: Int, smooth: Boolean)

	fun scrollBy(delta: Int, smooth: Boolean): Boolean

	/** @param scroll how far down in that page, for pages that scroll */
	fun jumpTo(position: Int, scroll: Int)

	fun getCurrentState(): ReaderState?

	fun zoomIn()

	fun zoomOut()

	fun onKeyDown(key: Key): Boolean
}

interface EngineHost {

	val isAnimationAllowed: Boolean

	fun attach(controller: EngineController)

	fun detach(controller: EngineController)

	fun onPagesVisible(first: Int, last: Int)

	/** What to say after the last page of a chapter. Null if that chapter is not known. */
	@Composable
	fun chapterEnd(chapterId: Long): ChapterEnd?

	fun openNextChapter()

	fun leave()
}

internal enum class ZoomKey { IN, OUT, RESET }

internal fun Key.zoomKey(): ZoomKey? = when (this) {
	Key.ZoomIn, Key.NumPadAdd, Key.Plus -> ZoomKey.IN
	Key.ZoomOut, Key.NumPadSubtract, Key.Minus -> ZoomKey.OUT
	Key.Escape -> ZoomKey.RESET
	else -> null
}
