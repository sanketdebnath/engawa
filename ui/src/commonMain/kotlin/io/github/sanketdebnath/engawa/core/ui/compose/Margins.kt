package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/** For a row that scrolls sideways: it runs to the edge of the screen, although its parent keeps a [margin]. */
fun Modifier.reachIntoMargins(margin: Dp) = layout { measurable, constraints ->
	val width = constraints.maxWidth + 2 * margin.roundToPx()
	val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
	layout(constraints.maxWidth, placeable.height) { placeable.place(-margin.roundToPx(), 0) }
}
