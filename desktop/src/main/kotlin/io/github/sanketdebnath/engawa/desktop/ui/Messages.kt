package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.EventFlow
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.undo
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString

/**
 * Says what has just been done or what went wrong, and takes it back if the reader wants that.
 *
 * @param actions null where only failures are reported
 */
@Composable
fun Messages(actions: EventFlow<ReversibleAction>?, errors: EventFlow<Throwable>, modifier: Modifier = Modifier) {
	val host = remember { SnackbarHostState() }
	LaunchedEffect(actions) {
		actions?.filterNotNull()?.collectLatest { event ->
			event.consume { action ->
				val answer = host.showSnackbar(
					message = getString(action.text),
					actionLabel = action.handle?.let { getString(Res.string.undo) },
					duration = SnackbarDuration.Long,
				)
				if (answer == SnackbarResult.ActionPerformed) {
					action.handle?.reverse()
				}
			}
		}
	}
	var error by remember { mutableStateOf<Throwable?>(null) }
	LaunchedEffect(errors) {
		errors.filterNotNull().collect { event -> event.consume { error = it } }
	}
	error?.let { shown ->
		val text = failureText(shown)
		LaunchedEffect(shown) {
			host.showSnackbar(text, duration = SnackbarDuration.Long)
			error = null
		}
	}
	SnackbarHost(host, modifier.widthIn(max = 440.dp)) { data ->
		Snackbar(data, shape = CircleShape, actionColor = MaterialTheme.colorScheme.inverseOnSurface)
	}
}
