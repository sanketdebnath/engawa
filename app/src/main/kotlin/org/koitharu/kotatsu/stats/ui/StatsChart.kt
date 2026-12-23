package org.koitharu.kotatsu.stats.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.hypot

private const val FULL_CIRCLE = 360f
private const val HOLE_FRACTION = 0.5f
private const val PRESSED_ALPHA = 0.7f

/**
 * The segment of a ring under the point ([dx], [dy]) from its centre, or -1.
 * Segments start at three o'clock and run clockwise, [shares] of the whole each.
 */
fun segmentAt(dx: Float, dy: Float, radius: Float, shares: List<Float>): Int {
	val distance = hypot(dx, dy)
	if (distance < radius * HOLE_FRACTION || distance > radius) {
		return -1
	}
	val touched = (Math.toDegrees(atan2(dy, dx).toDouble()).toFloat() + FULL_CIRCLE) % FULL_CIRCLE
	var end = 0f
	for ((i, share) in shares.withIndex()) {
		end += share * FULL_CIRCLE
		if (touched < end) {
			return i
		}
	}
	return -1
}

/** A ring of reading time. It is decoration for screen readers, because the list says the same. */
@Composable
fun StatsChart(
	shares: List<Float>,
	colors: List<Color>,
	onSegmentClick: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	var pressed by remember { mutableIntStateOf(-1) }
	val currentShares by rememberUpdatedState(shares)
	val currentOnClick by rememberUpdatedState(onSegmentClick)
	val ground = MaterialTheme.colorScheme.surface
	Canvas(
		modifier
			.aspectRatio(1f)
			.pointerInput(Unit) {
				fun find(offset: Offset) = segmentAt(
					dx = offset.x - size.width / 2f,
					dy = offset.y - size.height / 2f,
					radius = minOf(size.width, size.height) / 2f,
					shares = currentShares,
				)
				detectTapGestures(
					onPress = {
						pressed = find(it)
						tryAwaitRelease()
						pressed = -1
					},
					onTap = {
						val index = find(it)
						if (index >= 0) {
							currentOnClick(index)
						}
					},
				)
			},
	) {
		val separator = Stroke(2.dp.toPx())
		var angle = 0f
		shares.forEachIndexed { index, share ->
			val sweep = share * FULL_CIRCLE
			val color = colors.getOrElse(index) { Color.Gray }
			drawArc(color, angle, sweep, useCenter = true, alpha = if (index == pressed) PRESSED_ALPHA else 1f)
			drawArc(ground, angle, sweep, useCenter = true, style = separator)
			angle += sweep
		}
		drawCircle(ground, radius = size.minDimension / 2f * HOLE_FRACTION)
	}
}
