package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.sanketdebnath.engawa.core.util.ext.EventFlow
import kotlinx.coroutines.flow.filterNotNull

/** Answers what a view model reports once, such as that something is saved. */
@Composable
fun <T> OnEvent(events: EventFlow<T>, action: (T) -> Unit) {
	val latestAction by rememberUpdatedState(action)
	LaunchedEffect(events) {
		events.filterNotNull().collect { event -> event.consume { latestAction(it) } }
	}
}
