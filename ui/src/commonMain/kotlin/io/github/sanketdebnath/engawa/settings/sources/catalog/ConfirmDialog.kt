package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.cancelText

@Composable
fun ConfirmDialog(
	title: String,
	text: String,
	action: String,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit,
) {
	EngawaDialog(
		title = title,
		onDismiss = onDismiss,
		buttons = {
			DialogButton(cancelText(), onClick = onDismiss)
			DialogButton(action, onClick = onConfirm, isPrimary = true)
		},
	) {
		Text(
			text = text,
			modifier = Modifier.verticalScroll(rememberScrollState()),
			style = MaterialTheme.typography.bodyLarge,
		)
	}
}
