package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

private const val SOLID_PART = 0.55f

/** Keeps what scrolls away at the top from running through the clock and the buttons that float there. */
@Composable
fun TopFade(state: ScrollableState, height: Dp, modifier: Modifier = Modifier) {
	val color = MaterialTheme.colorScheme.surface
	val alpha by animateFloatAsState(if (state.canScrollBackward) 1f else 0f, label = "top fade")
	Box(
		modifier
			.fillMaxWidth()
			.height(height)
			.drawBehind {
				drawRect(Brush.verticalGradient(0f to color, SOLID_PART to color, 1f to Color.Transparent), alpha = alpha)
			},
	)
}
