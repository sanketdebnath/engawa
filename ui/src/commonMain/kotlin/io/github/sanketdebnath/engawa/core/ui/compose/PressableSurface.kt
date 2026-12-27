package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val PressedCorner = 12.dp
private val JoinedCorner = 10.dp

@Immutable
data class Corners(
	val topStart: Dp,
	val topEnd: Dp,
	val bottomEnd: Dp,
	val bottomStart: Dp,
) {

	constructor(all: Dp) : this(all, all, all, all)

	fun toShape() = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

	companion object {

		/** Items in a joined row: round on the outside, tight where they meet. */
		fun row(index: Int, count: Int, outer: Dp, inner: Dp = JoinedCorner): Corners {
			val start = if (index == 0) outer else inner
			val end = if (index == count - 1) outer else inner
			return Corners(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start)
		}

		fun column(index: Int, count: Int, outer: Dp, inner: Dp = JoinedCorner): Corners {
			val top = if (index == 0) outer else inner
			val bottom = if (index == count - 1) outer else inner
			return Corners(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
		}
	}
}

/** A surface whose corners tighten while it is pressed. */
@Composable
fun PressableSurface(
	onClick: () -> Unit,
	corners: Corners,
	color: Color,
	modifier: Modifier = Modifier,
	contentColor: Color = contentColorFor(color),
	isEnabled: Boolean = true,
	onLongClick: (() -> Unit)? = null,
	onLongClickLabel: String? = null,
	content: @Composable () -> Unit,
) {
	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val shape = RoundedCornerShape(
		topStart = animatedCorner(corners.topStart, isPressed),
		topEnd = animatedCorner(corners.topEnd, isPressed),
		bottomEnd = animatedCorner(corners.bottomEnd, isPressed),
		bottomStart = animatedCorner(corners.bottomStart, isPressed),
	)
	if (onLongClick == null) {
		Surface(
			onClick = onClick,
			modifier = modifier,
			enabled = isEnabled,
			shape = shape,
			color = color,
			contentColor = contentColor,
			interactionSource = interactionSource,
			content = content,
		)
	} else {
		// A clickable Surface has no long press
		Surface(
			modifier = modifier
				.clip(shape)
				.combinedClickable(
					interactionSource = interactionSource,
					indication = LocalIndication.current,
					enabled = isEnabled,
					role = Role.Button,
					onLongClickLabel = onLongClickLabel,
					onLongClick = onLongClick,
					onClick = onClick,
				),
			shape = shape,
			color = color,
			contentColor = contentColor,
			content = content,
		)
	}
}

@Composable
private fun animatedCorner(rest: Dp, isPressed: Boolean): Dp {
	val corner by animateDpAsState(
		targetValue = if (isPressed) PressedCorner else rest,
		animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
		label = "corner",
	)
	// The spring overshoots, and a negative corner is invalid
	return corner.coerceAtLeast(0.dp)
}
