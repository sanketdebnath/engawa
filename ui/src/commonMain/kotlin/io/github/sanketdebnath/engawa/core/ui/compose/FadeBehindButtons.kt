package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@Composable
fun FadeBehindButtons(content: @Composable () -> Unit) {
	Box(Modifier.fadeBehindButtons(), propagateMinConstraints = true) { content() }
}

/**
 * Keeps Android's three buttons readable above scrolling content that reaches the bottom of the window.
 * With gestures, or on a computer, there is nothing to protect.
 */
@Composable
fun Modifier.fadeBehindButtons(): Modifier {
	val color = MaterialTheme.colorScheme.surface
	val buttons = WindowInsets.tappableElement
	return drawWithContent {
		drawContent()
		val height = buttons.getBottom(this).toFloat()
		if (height > 0f) {
			val top = size.height - height
			drawRect(
				brush = Brush.verticalGradient(
					0f to color.copy(alpha = 0f),
					0.35f to color.copy(alpha = 0.9f),
					startY = top,
					endY = size.height,
				),
				topLeft = Offset(0f, top),
			)
		}
	}
}
