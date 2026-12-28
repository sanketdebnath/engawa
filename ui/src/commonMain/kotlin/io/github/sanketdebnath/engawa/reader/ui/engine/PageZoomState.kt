package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.splineBasedDecay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

private const val ZOOM_DURATION = 220
private const val ZOOMED_THRESHOLD = 1.05f
private const val DOUBLE_TAP_ZOOM = 2f

/** Moves and zooms the image of one page. */
internal class PageZoomState {

	var surface: PageSurface? = null

	/** Empty space on each side of the image. Two pages use it to meet in the middle. */
	var sideGap by mutableFloatStateOf(0f)
		private set

	private var minScale = 1f
	private var maxScale = 1f

	private val readySurface: PageSurface?
		get() = surface?.takeIf { it.hasImage }

	fun place(placement: PagePlacement) {
		val target = readySurface ?: return
		minScale = placement.minScale
		maxScale = maxOf(placement.minScale, placement.maxScale)
		target.limitScale(minScale, maxScale)
		show(target, placement.scale, placement.centerX, placement.centerY)
	}

	fun canPan(delta: Offset): Boolean {
		val target = readySurface ?: return false
		val current = target.imageCenter ?: return false
		return if (abs(delta.x) > abs(delta.y)) {
			PageAxis(target.imageWidth.toFloat(), target.viewWidth / target.imageScale, current.x).canMove(delta.x)
		} else {
			PageAxis(target.imageHeight.toFloat(), target.viewHeight / target.imageScale, current.y).canMove(delta.y)
		}
	}

	fun pan(delta: Offset) = transform(1f, Offset.Zero, delta)

	/** @param focus the point that stays under the fingers, measured from the middle of the page */
	fun transform(factor: Float, focus: Offset, pan: Offset) {
		val target = readySurface ?: return
		val current = target.imageCenter ?: return
		val oldScale = target.imageScale
		val newScale = (oldScale * factor).coerceIn(minScale, maxScale)
		show(
			target = target,
			scale = newScale,
			x = current.x + focus.x / oldScale - (focus.x + pan.x) / newScale,
			y = current.y + focus.y / oldScale - (focus.y + pan.y) / newScale,
		)
	}

	suspend fun animateZoomBy(factor: Float, focus: Offset = Offset.Zero) {
		val start = readySurface?.imageScale ?: return
		animateZoom(start, (start * factor).coerceIn(minScale, maxScale), focus)
	}

	suspend fun toggleZoom(focus: Offset) {
		val start = readySurface?.imageScale ?: return
		val target = if (start > minScale * ZOOMED_THRESHOLD) minScale else (minScale * DOUBLE_TAP_ZOOM)
		// Coming from a tap, the tapped spot moves to the middle
		animateZoom(start, target.coerceIn(minScale, maxScale), focus)
	}

	suspend fun resetZoom() {
		val start = readySurface?.imageScale ?: return
		animateZoom(start, minScale, Offset.Zero)
	}

	suspend fun fling(velocity: Velocity, density: Density) {
		if (readySurface == null) {
			return
		}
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

	private suspend fun animateZoom(from: Float, to: Float, focus: Offset) {
		if (from == to) {
			return
		}
		var last = from
		animate(from, to, animationSpec = tween(ZOOM_DURATION)) { value, _ ->
			transform(value / last, focus, Offset.Zero)
			last = value
		}
	}

	private fun show(target: PageSurface, scale: Float, x: Float, y: Float) {
		target.showAt(
			scale = scale,
			x = PageAxis(target.imageWidth.toFloat(), target.viewWidth / scale, x).clamp(x),
			y = PageAxis(target.imageHeight.toFloat(), target.viewHeight / scale, y).clamp(y),
		)
		sideGap = ((target.viewWidth - target.imageWidth * scale) / 2f).coerceAtLeast(0f)
	}
}
