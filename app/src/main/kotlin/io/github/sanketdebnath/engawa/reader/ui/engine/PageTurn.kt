package io.github.sanketdebnath.engawa.reader.ui.engine

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.sanketdebnath.engawa.core.prefs.ReaderAnimation
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode

private const val TURN_ANGLE = 120f
private const val CAMERA_DISTANCE_PX = 20_000f
private const val HALF_WAY = 0.5f

/** Which way a page travels on screen: 1 if the next page comes from the right or from below. */
@Composable
private fun direction(mode: ReaderMode): Int {
	val isRightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
	return if (mode != ReaderMode.VERTICAL && (mode == ReaderMode.REVERSED) != isRightToLeft) -1 else 1
}

/** Replaces the plain slide with the chosen animation. Everything is read while drawing, so nothing recomposes. */
@Composable
internal fun Modifier.pageTurn(
	pager: PagerState,
	index: Int,
	mode: ReaderMode,
	animation: ReaderAnimation,
): Modifier {
	val direction = direction(mode)
	val isVertical = mode == ReaderMode.VERTICAL
	if (animation == ReaderAnimation.DEFAULT) {
		return clipToBounds()
	}
	// The page that leaves lies on top of the one that comes
	return zIndex(-index.toFloat()).graphicsLayer {
		// 0 is the page on screen, 1 the next one, -1 the one before
		val position = index - pager.currentPage - pager.currentPageOffsetFraction
		val stay = -position * direction
		if (isVertical) translationY = stay * size.height else translationX = stay * size.width
		clip = true
		when (animation) {
			ReaderAnimation.DEFAULT -> Unit
			ReaderAnimation.NONE -> alpha = if (position > -HALF_WAY && position <= HALF_WAY) 1f else 0f
			ReaderAnimation.ADVANCED -> {
				cameraDistance = CAMERA_DISTANCE_PX / density / 160f
				alpha = if (position < -1f || position > 1f) 0f else 1f
				val turned = position.coerceIn(-1f, 0f)
				if (isVertical) {
					transformOrigin = TransformOrigin(0.5f, 0.2f)
					rotationX = -TURN_ANGLE * turned
				} else {
					transformOrigin = TransformOrigin(if (direction > 0) 0f else 1f, 0.5f)
					rotationY = TURN_ANGLE * turned * direction
				}
			}
		}
	}
}

@Composable
internal fun BoxScope.PageNumber(number: Int, isAtStart: Boolean) {
	val margin = 8.dp + with(LocalDensity.current) { bottomCornerRadius(isAtStart).toDp() }
	Text(
		text = number.toString(),
		modifier = Modifier
			.align(if (isAtStart) Alignment.BottomStart else Alignment.BottomEnd)
			.padding(margin),
		style = MaterialTheme.typography.bodyMedium,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

/** The number must not disappear behind a rounded corner of the screen. */
@Composable
private fun bottomCornerRadius(isAtStart: Boolean): Int {
	if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
		return 0
	}
	val isLeft = isAtStart == (LocalLayoutDirection.current == LayoutDirection.Ltr)
	val corner = if (isLeft) RoundedCorner.POSITION_BOTTOM_LEFT else RoundedCorner.POSITION_BOTTOM_RIGHT
	return LocalView.current.rootWindowInsets?.getRoundedCorner(corner)?.radius ?: 0
}
