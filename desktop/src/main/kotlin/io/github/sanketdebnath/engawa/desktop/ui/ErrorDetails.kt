package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.util.ext.getCauseUrl
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.copy_error
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import org.jetbrains.compose.resources.stringResource

/** What went wrong in the words of the program, for a report about it. */
@Composable
fun ErrorDetails(title: String, error: Throwable, onDismiss: () -> Unit) {
	val website = generateSequence(error) { it.cause }.firstNotNullOfOrNull { it.getCauseUrl() }?.let(::webAddress)
	CloseOnEscape(onDismiss)
	EngawaDialog(
		title = title,
		onDismiss = onDismiss,
		buttons = {
			DialogButton(stringResource(Res.string.copy_error), onClick = {
				copyText(error.stackTraceToString())
				onDismiss()
			})
			if (website != null) {
				DialogButton(stringResource(Res.string.open_website), onClick = { openWebsite(website) })
			}
		},
	) {
		Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
			Text(failureText(error), style = MaterialTheme.typography.bodyLarge)
			Surface(
				Modifier.fillMaxWidth(),
				shape = RoundedCornerShape(18.dp),
				color = MaterialTheme.colorScheme.surfaceContainerLow,
			) {
				SelectionContainer {
					Text(
						listOfNotNull(error.javaClass.simpleName, error.message).joinToString(": "),
						Modifier.padding(16.dp),
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						style = MaterialTheme.typography.bodyMedium,
					)
				}
			}
		}
	}
}
