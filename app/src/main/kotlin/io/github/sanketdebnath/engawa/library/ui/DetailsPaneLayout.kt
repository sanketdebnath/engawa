package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Below this a window has no room for a Deck and a pane side by side. */
private const val PANE_MIN_WINDOW_WIDTH = 840

/** A phone on its side is wide enough, but too short, and keeps the layout it has. */
private const val PANE_MIN_WINDOW_HEIGHT = 480

private const val PANE_WIDTH_FRACTION = 0.37f
private const val PANE_MIN_WIDTH = 320
private const val PANE_MAX_WIDTH = 470
internal val PaneMargin = 20.dp

internal const val NO_SELECTION = 0L

internal fun hasRoomForPane(windowWidthDp: Int, windowHeightDp: Int): Boolean =
	windowWidthDp >= PANE_MIN_WINDOW_WIDTH && windowHeightDp >= PANE_MIN_WINDOW_HEIGHT

internal fun paneWidthDp(windowWidthDp: Int): Int =
	(windowWidthDp * PANE_WIDTH_FRACTION).toInt().coerceIn(PANE_MIN_WIDTH, PANE_MAX_WIDTH)

/**
 * The manga a list has chosen for the pane.
 *
 * @param tappedId the cover tapped in the grid, or the last card in front of the Deck
 */
class PaneSelection(
	val isShown: Boolean,
	val tappedId: Long,
	val onSelect: (Long) -> Unit,
)

/**
 * The manga the pane shows, as an index in [ids], or -1 for none. The Deck shows the card in front,
 * the grid the cover that was tapped, if it is still in the list.
 */
internal fun paneIndex(ids: List<Long>, isGrid: Boolean, tappedId: Long, currentPage: Int): Int = when {
	isGrid -> ids.indexOf(tappedId)
	currentPage in ids.indices -> currentPage
	else -> -1
}

/**
 * [content] stays at the same place with and without a pane, so that its saved state survives a window
 * that changes between the two.
 */
@Composable
internal fun BesidePane(pane: (@Composable () -> Unit)?, content: @Composable () -> Unit) {
	Row(Modifier.fillMaxSize()) {
		Box(
			Modifier
				.weight(1f)
				.fillMaxHeight(),
		) {
			content()
		}
		pane?.invoke()
	}
}

/** The card at the end of a wide window that a pane is drawn on. */
@Composable
internal fun PaneSurface(width: Int, content: @Composable () -> Unit) {
	Surface(
		modifier = Modifier
			.windowInsetsPadding(
				WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
			)
			.padding(top = PaneMargin, end = PaneMargin, bottom = PaneMargin)
			.width(width.dp)
			.fillMaxHeight(),
		shape = RoundedCornerShape(40.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
		content = content,
	)
}
