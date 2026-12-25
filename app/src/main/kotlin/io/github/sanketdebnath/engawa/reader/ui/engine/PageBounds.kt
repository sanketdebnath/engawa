package io.github.sanketdebnath.engawa.reader.ui.engine

import io.github.sanketdebnath.engawa.core.model.ZoomMode

private const val EDGE_TOLERANCE = 1f

/** One axis of a zoomed page: which part of the image is visible. Everything is in image pixels. */
internal data class PageAxis(
	val imageSize: Float,
	val visibleSize: Float,
	val center: Float,
) {

	/** @param delta how far a finger moved. Moving it forwards shows what is before the visible part. */
	fun canMove(delta: Float): Boolean = when {
		delta > 0f -> center - visibleSize / 2f > EDGE_TOLERANCE
		delta < 0f -> center + visibleSize / 2f < imageSize - EDGE_TOLERANCE
		else -> false
	}

	/** An image smaller than the screen stays in the middle, a larger one never shows a gap at its edge. */
	fun clamp(target: Float): Float = if (visibleSize >= imageSize) {
		imageSize / 2f
	} else {
		target.coerceIn(visibleSize / 2f, imageSize - visibleSize / 2f)
	}
}

/** How a page is placed when it opens. Scales are screen pixels per image pixel. */
internal data class PagePlacement(
	val minScale: Float,
	val maxScale: Float,
	val scale: Float,
	val centerX: Float,
	val centerY: Float,
)

/**
 * @param startsRight whether reading starts at the right edge of the page
 * @param isHalf whether the page shares the screen with another one. It then always shows completely.
 */
internal fun placePage(
	viewWidth: Int,
	viewHeight: Int,
	imageWidth: Int,
	imageHeight: Int,
	zoomMode: ZoomMode,
	startsRight: Boolean,
	isHalf: Boolean,
): PagePlacement {
	val widthScale = viewWidth / imageWidth.toFloat()
	val heightScale = viewHeight / imageHeight.toFloat()
	val insideScale = minOf(widthScale, heightScale)
	val maxScale = 2f * maxOf(widthScale, heightScale)
	val startX = if (startsRight) imageWidth.toFloat() else 0f
	val middleX = imageWidth / 2f
	val middleY = imageHeight / 2f
	return when (if (isHalf) ZoomMode.FIT_CENTER else zoomMode) {
		ZoomMode.FIT_CENTER -> PagePlacement(insideScale, maxScale, insideScale, middleX, middleY)
		ZoomMode.FIT_HEIGHT -> PagePlacement(heightScale, maxScale, heightScale, startX, middleY)
		ZoomMode.FIT_WIDTH -> PagePlacement(widthScale, maxScale, widthScale, middleX, 0f)
		ZoomMode.KEEP_START -> PagePlacement(insideScale, maxScale, maxScale, startX, 0f)
	}
}
