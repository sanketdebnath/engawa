package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/** How much of a cover shows through the ground. */
const val BACKDROP_ALPHA = 0.42f

private val SideFade = 72.dp

/** At [BACKDROP_ALPHA] a white cover turns the dark ground so grey that text on it falls below a contrast of 4.5. */
private val DimWhite = ColorFilter.tint(Color(0xFFCCCCCC), BlendMode.Modulate)

/** For the covers behind text. The light ground needs nothing, because dark text stays readable on it. */
@Composable
fun backdropFilter(): ColorFilter? =
	DimWhite.takeIf { MaterialTheme.colorScheme.surface.luminance() < 0.5f }

/** On tablets a rail or pane stands beside the tinted ground, which would end there in a hard line. */
@Composable
fun Modifier.fadeIntoNeighbours(): Modifier {
	val ground = MaterialTheme.colorScheme.surface
	val windowWidth = LocalWindowInfo.current.containerSize.width
	var bounds by remember { mutableStateOf(Rect.Zero) }
	return onGloballyPositioned { bounds = it.boundsInWindow() }
		.drawWithContent {
			drawContent()
			val fade = Size(SideFade.toPx(), size.height)
			val clear = ground.copy(alpha = 0f)
			if (bounds.left > 0f) {
				drawRect(Brush.horizontalGradient(listOf(ground, clear), endX = fade.width), size = fade)
			}
			if (bounds.right < windowWidth) {
				val start = size.width - fade.width
				drawRect(
					brush = Brush.horizontalGradient(listOf(clear, ground), startX = start, endX = size.width),
					topLeft = Offset(start, 0f),
					size = fade,
				)
			}
		}
}
