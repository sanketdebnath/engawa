package org.koitharu.kotatsu.settings.sources.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.TonalButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmDialog(
	title: String,
	text: String,
	action: String,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit,
) {
	BasicAlertDialog(onDismissRequest = onDismiss) {
		Surface(
			modifier = Modifier.widthIn(max = 420.dp),
			shape = RoundedCornerShape(36.dp),
			color = MaterialTheme.colorScheme.surfaceContainerHigh,
			contentColor = MaterialTheme.colorScheme.onSurface,
		) {
			Column(
				modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 18.dp),
				verticalArrangement = Arrangement.spacedBy(16.dp),
			) {
				Text(
					text = title,
					modifier = Modifier.semantics { heading() },
					style = MaterialTheme.typography.titleLarge,
				)
				Text(
					text = text,
					modifier = Modifier
						.weight(1f, fill = false)
						.verticalScroll(rememberScrollState()),
					style = MaterialTheme.typography.bodyLarge,
				)
				FlowRow(
					modifier = Modifier.align(Alignment.End),
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					TonalButton(title = stringResource(android.R.string.cancel), onClick = onDismiss)
					PrimaryButton(title = action, onClick = onConfirm)
				}
			}
		}
	}
}
