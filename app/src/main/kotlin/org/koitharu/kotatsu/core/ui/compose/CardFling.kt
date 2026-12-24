package org.koitharu.kotatsu.core.ui.compose

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val MinFlingVelocity = 400.dp

/**
 * One card per swipe. The pager's own behaviour compares the length of the drag with the width of a page, without the
 * gap between pages, and springs back after a drag that is about as long as the card. Cards are narrower than the
 * screen, so a thumb does that easily.
 */
@Composable
internal fun rememberCardFling(pagerState: PagerState): TargetedFlingBehavior {
	val startPage = remember(pagerState) { mutableIntStateOf(pagerState.currentPage) }
	LaunchedEffect(pagerState) {
		pagerState.interactionSource.interactions.collect {
			if (it is DragInteraction.Start) {
				startPage.intValue = pagerState.currentPage
			}
		}
	}
	val minVelocity = with(LocalDensity.current) { MinFlingVelocity.toPx() }
	val decay = rememberSplineBasedDecay<Float>()
	return remember(pagerState, minVelocity, decay) {
		val provider = object : SnapLayoutInfoProvider {
			override fun calculateApproachOffset(velocity: Float, decayOffset: Float) = 0f

			override fun calculateSnapOffset(velocity: Float): Float {
				val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
				val direction = if (velocity > minVelocity) 1 else if (velocity < -minVelocity) -1 else 0
				val target = findTargetCard(position, startPage.intValue, direction)
					.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
				return (target - position) * (pagerState.layoutInfo.pageSize + pagerState.layoutInfo.pageSpacing)
			}
		}
		snapFlingBehavior(provider, decay, spring(stiffness = Spring.StiffnessMediumLow))
	}
}

/**
 * @param position of the deck, 1.5 is halfway between the second and the third card
 * @param start the card on which the swipe began
 * @param direction 1 for a fling to the next card, -1 to the previous one, 0 when the finger stopped first
 */
internal fun findTargetCard(position: Float, start: Int, direction: Int): Int = when {
	direction > 0 -> ceil(position).toInt()
	direction < 0 -> floor(position).toInt()
	else -> position.roundToInt()
}.coerceIn(start - 1, start + 1)
