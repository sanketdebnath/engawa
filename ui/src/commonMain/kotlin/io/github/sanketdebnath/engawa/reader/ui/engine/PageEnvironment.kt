package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import io.github.sanketdebnath.engawa.reader.ui.FloatingBars
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage

/** What the page engine leaves to the platform: getting the image of a page, and drawing it. */
@Stable
interface PageEnvironment {

	/** Where the buttons of failed pages are. */
	val controls: FloatingBars

	fun handle(page: ReaderPage, isStrip: Boolean): PageHandle

	@Composable
	fun problemOf(error: Throwable): PageProblem

	/** How far a corner of the screen reaches into the picture, in pixels. */
	@Composable
	fun bottomCornerRadius(isLeft: Boolean): Int
}

/** @param retryLabel what the button does, which can be more than trying again */
class PageProblem(val text: String, val retryLabel: String, val hasDetails: Boolean)

/** One page while it is on screen or close to it. */
@Stable
interface PageHandle {

	val page: ReaderPage

	/** Null until [Image] has been drawn. */
	val surface: PageSurface?

	fun load()

	/** Asked for by the reader. */
	fun retry()

	fun showErrorDetails()

	/** Stops loading and lets go of the image. */
	fun close()

	@Composable
	fun progress(): State<PageProgress>

	/**
	 * @param isForeground whether the reader looks at this page now, not at one next to it
	 * @param onReady the size of the image is known, or changed
	 */
	@Composable
	fun Image(settings: ReaderSettings, isForeground: Boolean, modifier: Modifier, onReady: (PageSurface) -> Unit)
}

sealed interface PageProgress {

	/** @param percent below 0 while it is not known */
	data class Loading(val percent: Int) : PageProgress

	/** The file is there and gets turned into one that can be shown. */
	data object Converting : PageProgress

	data object Preparing : PageProgress

	data object Shown : PageProgress

	data class Failed(val error: Throwable) : PageProgress
}

/**
 * Shows any part of one image at any size. Image points are counted in pixels of the image, and a scale is in screen
 * pixels per image pixel.
 */
interface PageSurface {

	/** Until then the sizes and the scale mean nothing. */
	val hasImage: Boolean
	val imageWidth: Int
	val imageHeight: Int
	val viewWidth: Int
	val viewHeight: Int
	val imageScale: Float

	/** The point of the image in the middle of the view. */
	val imageCenter: Offset?

	fun limitScale(min: Float, max: Float)

	fun showAt(scale: Float, x: Float, y: Float)

	/** Fits the image to [viewWidth] and shows the part of it that starts [top] pixels down. */
	fun showStrip(top: Int, viewWidth: Int, viewHeight: Int)
}

/** Loads [page] for as long as this is composed. */
@Composable
internal fun rememberPageHandle(page: ReaderPage, environment: PageEnvironment, isStrip: Boolean): PageHandle {
	val handle = remember(page, environment, isStrip) { environment.handle(page, isStrip) }
	DisposableEffect(handle) {
		handle.load()
		onDispose { handle.close() }
	}
	return handle
}
