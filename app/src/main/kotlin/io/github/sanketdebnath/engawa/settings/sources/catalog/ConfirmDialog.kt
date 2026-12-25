package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog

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
			DialogButton(stringResource(android.R.string.cancel), onClick = onDismiss)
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
