package io.github.sanketdebnath.engawa.reader.ui.engine

import android.view.KeyEvent
import androidx.compose.runtime.Composable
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

	fun onKeyDown(event: KeyEvent): Boolean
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

internal fun KeyEvent.zoomKey(): ZoomKey? = when (keyCode) {
	KeyEvent.KEYCODE_ZOOM_IN, KeyEvent.KEYCODE_NUMPAD_ADD, KeyEvent.KEYCODE_PLUS -> ZoomKey.IN
	KeyEvent.KEYCODE_ZOOM_OUT, KeyEvent.KEYCODE_NUMPAD_SUBTRACT, KeyEvent.KEYCODE_MINUS -> ZoomKey.OUT
	KeyEvent.KEYCODE_ESCAPE -> ZoomKey.RESET
	else -> null
}
