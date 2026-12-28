package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.snapshots.Snapshot

/**
 * A list keeps its first visible row in place, so whatever arrives above it later would stay out of sight.
 * To be called right before the list, where its content changes. A list that was scrolled is left alone.
 *
 * Not a composable, because Compose would skip it while the state is the same object.
 */
fun LazyListState.stayAtTop() = Snapshot.withoutReadObservation {
	if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) {
		requestScrollToItem(0)
	}
}

/** The same for a grid. */
fun LazyGridState.stayAtTop() = Snapshot.withoutReadObservation {
	if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) {
		requestScrollToItem(0)
	}
}
