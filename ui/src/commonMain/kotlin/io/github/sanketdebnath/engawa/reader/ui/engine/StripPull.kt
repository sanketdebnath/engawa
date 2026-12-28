package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.pull_bottom_no_next
import io.github.sanketdebnath.engawa.ui.resources.pull_to_next_chapter
import io.github.sanketdebnath.engawa.ui.resources.pull_to_prev_chapter
import io.github.sanketdebnath.engawa.ui.resources.pull_top_no_prev
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.sign

private const val PULL_THRESHOLD = 0.3f

/** Pulling past the end of a chapter opens the one next to it. */
@Stable
class StripPullState(
	private val viewportHeight: () -> Int,
	private val onPulled: (delta: Int) -> Unit,
) : NestedScrollConnection {

	/** Positive at the top, where the chapter before is. 1 and more opens it when released. */
	var progress by mutableFloatStateOf(0f)
		private set

	private var distance = 0f

	override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
		if (distance == 0f || source != NestedScrollSource.UserInput || available.y.sign == distance.sign) {
			return Offset.Zero
		}
		val consumed = if (abs(available.y) > abs(distance)) -distance else available.y
		update(distance + consumed)
		return Offset(0f, consumed)
	}

	override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
		if (source != NestedScrollSource.UserInput || available.y == 0f) {
			return Offset.Zero
		}
		update(distance + available.y)
		return Offset(0f, available.y)
	}

	override suspend fun onPreFling(available: Velocity): Velocity {
		if (distance == 0f) {
			return Velocity.Zero
		}
		val pulled = progress
		update(0f)
		when {
			pulled >= 1f -> onPulled(-1)
			pulled <= -1f -> onPulled(1)
		}
		return available
	}

	private fun update(newDistance: Float) {
		distance = newDistance
		progress = distance / (viewportHeight().coerceAtLeast(1) * PULL_THRESHOLD)
	}
}

@Composable
fun StripPullHints(pull: StripPullState, hasPrevious: Boolean, hasNext: Boolean) {
	Box(
		Modifier
			.fillMaxSize()
			.systemBarsPadding()
			.padding(16.dp),
	) {
		PullHint(
			text = stringResource(if (hasPrevious) Res.string.pull_to_prev_chapter else Res.string.pull_top_no_prev),
			alignment = Alignment.TopCenter,
			progress = { pull.progress },
		)
		PullHint(
			text = stringResource(if (hasNext) Res.string.pull_to_next_chapter else Res.string.pull_bottom_no_next),
			alignment = Alignment.BottomCenter,
			progress = { -pull.progress },
		)
	}
}

@Composable
private fun BoxScope.PullHint(text: String, alignment: Alignment, progress: () -> Float) {
	Surface(
		modifier = Modifier
			.align(alignment)
			.graphicsLayer {
				val visible = progress().coerceIn(0f, 1f)
				alpha = visible
				scaleX = 0.9f + 0.1f * visible
				scaleY = scaleX
			},
		shape = CircleShape,
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Text(
			text = text,
			modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
			style = MaterialTheme.typography.bodyLarge,
		)
	}
}
