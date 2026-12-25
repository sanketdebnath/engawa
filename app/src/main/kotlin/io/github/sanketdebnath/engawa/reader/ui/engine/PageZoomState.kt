package io.github.sanketdebnath.engawa.reader.ui.engine

import android.graphics.PointF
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
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView

private const val ZOOM_DURATION = 220
private const val ZOOMED_THRESHOLD = 1.05f
private const val DOUBLE_TAP_ZOOM = 2f

/** Moves and zooms the image of one page. */
internal class PageZoomState {

	var view: PageImageView? = null

	/** Empty space on each side of the image. Two pages use it to meet in the middle. */
	var sideGap by mutableFloatStateOf(0f)
		private set

	private var minScale = 1f
	private var maxScale = 1f
	private val center = PointF()

	private val isReady: Boolean
		get() = view?.isReady == true

	fun place(placement: PagePlacement) {
		val target = view?.takeIf { it.isReady } ?: return
		minScale = placement.minScale
		maxScale = maxOf(placement.minScale, placement.maxScale)
		target.maxScale = maxScale
		target.minimumScaleType = SubsamplingScaleImageView.SCALE_TYPE_CUSTOM
		target.minScale = minScale
		show(target, placement.scale, placement.centerX, placement.centerY)
	}

	fun canPan(delta: Offset): Boolean {
		val target = view?.takeIf { it.isReady } ?: return false
		val current = target.getCenter() ?: return false
		return if (kotlin.math.abs(delta.x) > kotlin.math.abs(delta.y)) {
			PageAxis(target.sWidth.toFloat(), target.width / target.scale, current.x).canMove(delta.x)
		} else {
			PageAxis(target.sHeight.toFloat(), target.height / target.scale, current.y).canMove(delta.y)
		}
	}

	fun pan(delta: Offset) = transform(1f, Offset.Zero, delta)

	/** @param focus the point that stays under the fingers, measured from the middle of the page */
	fun transform(factor: Float, focus: Offset, pan: Offset) {
		val target = view?.takeIf { it.isReady } ?: return
		val current = target.getCenter() ?: return
		val oldScale = target.scale
		val newScale = (oldScale * factor).coerceIn(minScale, maxScale)
		show(
			target = target,
			scale = newScale,
			x = current.x + focus.x / oldScale - (focus.x + pan.x) / newScale,
			y = current.y + focus.y / oldScale - (focus.y + pan.y) / newScale,
		)
	}

	suspend fun animateZoomBy(factor: Float, focus: Offset = Offset.Zero) {
		val start = view?.takeIf { it.isReady }?.scale ?: return
		animateZoom(start, (start * factor).coerceIn(minScale, maxScale), focus)
	}

	suspend fun toggleZoom(focus: Offset) {
		val start = view?.takeIf { it.isReady }?.scale ?: return
		val target = if (start > minScale * ZOOMED_THRESHOLD) minScale else (minScale * DOUBLE_TAP_ZOOM)
		// Coming from a tap, the tapped spot moves to the middle
		animateZoom(start, target.coerceIn(minScale, maxScale), focus)
	}

	suspend fun resetZoom() {
		val start = view?.takeIf { it.isReady }?.scale ?: return
		animateZoom(start, minScale, Offset.Zero)
	}

	suspend fun fling(velocity: Velocity, density: Density) {
		if (!isReady) {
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

	private fun show(target: PageImageView, scale: Float, x: Float, y: Float) {
		center.set(
			PageAxis(target.sWidth.toFloat(), target.width / scale, x).clamp(x),
			PageAxis(target.sHeight.toFloat(), target.height / scale, y).clamp(y),
		)
		target.setScaleAndCenter(scale, center)
		sideGap = ((target.width - target.sWidth * scale) / 2f).coerceAtLeast(0f)
	}
}
