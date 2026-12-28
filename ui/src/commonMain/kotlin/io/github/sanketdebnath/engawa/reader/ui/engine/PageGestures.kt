package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

private const val QUICK_ZOOM_SPEED = 0.005f

private val DoubleTapDistance = 72.dp

/** What a zoomable surface does with the fingers. Points are measured from its middle. */
internal interface ZoomTarget {

	/** Whether a drag this way moves the image. If not, it is left to the pager or list. */
	fun canPan(delta: Offset): Boolean

	fun pan(delta: Offset)

	fun transform(factor: Float, focus: Offset, pan: Offset)

	suspend fun toggleZoom(focus: Offset)

	suspend fun fling(velocity: Velocity)
}

private enum class Drag { UNDECIDED, IMAGE, QUICK_ZOOM, OTHER }

/**
 * Pinch, double tap, double tap and drag, and panning.
 *
 * @param pass [PointerEventPass.Initial] sees the fingers before a list inside of this does,
 * [PointerEventPass.Main] sees them before a pager around this does
 */
internal fun Modifier.zoomGestures(target: ZoomTarget, pass: PointerEventPass): Modifier = pointerInput(target, pass) {
	coroutineScope {
		ZoomGestureDetector(target, pass, viewConfiguration, this).run {
			awaitEachGesture { detect() }
		}
	}
}

private class ZoomGestureDetector(
	private val target: ZoomTarget,
	private val pass: PointerEventPass,
	private val viewConfiguration: ViewConfiguration,
	private val scope: CoroutineScope,
) {

	private var animation: Job? = null
	private var lastTapTime = 0L
	private var lastTapPosition = Offset.Unspecified

	suspend fun AwaitPointerEventScope.detect() {
		val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
		animation?.cancel()
		val isSecondTap = isSecondTap(down)
		lastTapPosition = Offset.Unspecified
		val velocity = VelocityTracker()
		velocity.addPointerInputChange(down)
		val middle = Offset(size.width / 2f, size.height / 2f)
		var drag = Drag.UNDECIDED
		var wasPinched = false
		var total = Offset.Zero
		var last = down
		while (true) {
			val event = awaitPointerEvent(pass)
			val pressed = event.changes.filter { it.pressed }
			if (pressed.isEmpty()) {
				last = event.changes.firstOrNull { it.id == last.id } ?: last
				// A drag that was left to the pager needs its end too, or it has no speed to turn the page with
				if (drag == Drag.IMAGE || drag == Drag.QUICK_ZOOM || (isSecondTap && drag == Drag.UNDECIDED)) {
					last.consume()
				}
				break
			}
			if (pressed.size > 1) {
				pinch(event, middle)
				wasPinched = true
				drag = Drag.IMAGE
				velocity.resetTracking()
				last = pressed.first()
				continue
			}
			val change = pressed.first()
			if (change.id != last.id) {
				velocity.resetTracking()
			}
			last = change
			if (change.isConsumed && drag == Drag.UNDECIDED) {
				drag = Drag.OTHER
			}
			val delta = change.positionChange()
			total += delta
			velocity.addPointerInputChange(change)
			var moved = delta
			if (drag == Drag.UNDECIDED && total.getDistance() > viewConfiguration.touchSlop) {
				drag = decide(isSecondTap, total)
				moved = total
			}
			when (drag) {
				Drag.IMAGE -> {
					target.pan(moved)
					change.consume()
				}

				Drag.QUICK_ZOOM -> {
					target.transform(exp(delta.y * QUICK_ZOOM_SPEED), down.position - middle, Offset.Zero)
					change.consume()
				}

				Drag.UNDECIDED, Drag.OTHER -> Unit
			}
		}
		finish(drag, wasPinched, isSecondTap, down, last, velocity, middle)
	}

	private fun decide(isSecondTap: Boolean, total: Offset): Drag = when {
		isSecondTap && abs(total.y) > abs(total.x) -> Drag.QUICK_ZOOM
		target.canPan(total) -> Drag.IMAGE
		else -> Drag.OTHER
	}

	private fun pinch(event: PointerEvent, middle: Offset) {
		val centroid = event.calculateCentroid(useCurrent = false)
		if (centroid.isSpecified) {
			target.transform(event.calculateZoom(), centroid - middle, event.calculatePan())
		}
		event.changes.forEach { it.consume() }
	}

	private fun finish(
		drag: Drag,
		wasPinched: Boolean,
		isSecondTap: Boolean,
		down: PointerInputChange,
		up: PointerInputChange,
		velocity: VelocityTracker,
		middle: Offset,
	) {
		val isTap = drag == Drag.UNDECIDED && up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
		when {
			drag == Drag.IMAGE && !wasPinched -> {
				val limit = viewConfiguration.maximumFlingVelocity
				val speed = velocity.calculateVelocity(Velocity(limit, limit))
				animation = scope.launch { target.fling(speed) }
			}

			isTap && isSecondTap -> animation = scope.launch { target.toggleZoom(down.position - middle) }
			isTap -> {
				lastTapTime = up.uptimeMillis
				lastTapPosition = up.position
			}
		}
	}

	private fun Density.isSecondTap(down: PointerInputChange): Boolean = lastTapPosition.isSpecified &&
		down.uptimeMillis - lastTapTime in 0..viewConfiguration.doubleTapTimeoutMillis &&
		(down.position - lastTapPosition).getDistance() < DoubleTapDistance.toPx()
}
