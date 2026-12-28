package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

internal const val STRIP_MIN_SCALE = 0.5f
internal const val STRIP_MAX_SCALE = 2.5f
private const val STRIP_DOUBLE_TAP_SCALE = 2f
private const val ZOOM_DURATION = 220

/**
 * Zoom of the whole strip of pages. The list is laid out as high as the part of it that is visible, so moving up and
 * down is always the list scrolling. Only sideways movement is kept here.
 */
@Stable
internal class StripZoomState(
	private val list: LazyListState,
	private val density: Density,
) : ZoomTarget {

	var viewport by mutableStateOf(IntSize.Zero)

	var scale by mutableFloatStateOf(1f)
		private set

	/** Where the left edge of the strip is on the screen. */
	var offsetX by mutableFloatStateOf(0f)
		private set

	/** The height of the visible part, in the pixels of the list. */
	val visibleHeight: Float
		get() = viewport.height / scale

	fun reset(newScale: Float) {
		scale = newScale
		offsetX = clampX(offsetX, newScale)
	}

	fun onViewportChanged(size: IntSize) {
		viewport = size
		offsetX = clampX(offsetX, scale)
	}

	override fun canPan(delta: Offset): Boolean = when {
		scale <= 1f -> false
		abs(delta.x) > abs(delta.y) -> true
		// At the end the list takes over, which can then open the next chapter
		delta.y < 0f -> list.canScrollForward
		else -> list.canScrollBackward
	}

	override fun pan(delta: Offset) {
		offsetX = clampX(offsetX + delta.x, scale)
		if (delta.y != 0f) {
			list.dispatchRawDelta(-delta.y / scale)
		}
	}

	override fun transform(factor: Float, focus: Offset, pan: Offset) {
		val newScale = (scale * factor).coerceIn(STRIP_MIN_SCALE, STRIP_MAX_SCALE)
		val focusX = focus.x + viewport.width / 2f
		val focusY = focus.y + viewport.height / 2f
		val scroll = focusY / scale - (focusY + pan.y) / newScale
		offsetX = clampX(focusX + pan.x - (focusX - offsetX) * newScale / scale, newScale)
		scale = newScale
		list.dispatchRawDelta(scroll)
	}

	override suspend fun toggleZoom(focus: Offset) = animateZoomTo(if (scale != 1f) 1f else STRIP_DOUBLE_TAP_SCALE, focus)

	override suspend fun fling(velocity: Velocity) {
		var last = Offset.Zero
		AnimationState(
			typeConverter = Offset.VectorConverter,
			initialValue = Offset.Zero,
			initialVelocityVector = AnimationVector2D(velocity.x, velocity.y),
		).animateDecay(splineBasedDecay(density)) {
			pan(value - last)
			last = value
		}
	}

	suspend fun animateZoomTo(target: Float, focus: Offset = Offset.Zero) {
		val end = target.coerceIn(STRIP_MIN_SCALE, STRIP_MAX_SCALE)
		animate(scale, end, animationSpec = tween(ZOOM_DURATION)) { value, _ ->
			transform(value / scale, focus, Offset.Zero)
		}
	}

	private fun clampX(x: Float, forScale: Float): Float {
		val hidden = viewport.width * (1f - forScale)
		return if (forScale > 1f) x.coerceIn(hidden, 0f) else hidden / 2f
	}
}
