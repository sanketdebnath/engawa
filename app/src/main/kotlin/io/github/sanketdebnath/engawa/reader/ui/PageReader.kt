package io.github.sanketdebnath.engawa.reader.ui

import android.view.KeyEvent

interface ZoomControlListener {

	fun onZoomIn()

	fun onZoomOut()
}

/** What the reader screen asks of whichever page engine is showing the pages. */
interface PageReader : ZoomControlListener {

	/** Positive moves on in the story, whichever way the pages run. */
	fun switchPageBy(delta: Int)

	/** @param position in all loaded pages, in story order */
	fun switchPageTo(position: Int, smooth: Boolean)

	/** @return false if the pages do not scroll, so that the caller turns the page instead */
	fun scrollBy(delta: Int, smooth: Boolean): Boolean

	fun getCurrentState(): ReaderState?

	/** Whether a button of the engine itself is here, so that a tap on it does not also turn the page. */
	fun hasControlAt(rawX: Int, rawY: Int): Boolean = false

	/** Keys that zoom or move the page. They come before the keys that turn it. */
	fun onKeyDown(event: KeyEvent): Boolean = false
}
