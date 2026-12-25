package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The Compose twin of the dialog overlay in styles.xml. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngawaDialog(
	title: String?,
	onDismiss: () -> Unit,
	buttons: @Composable () -> Unit,
	content: @Composable () -> Unit,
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
				if (title != null) {
					Text(
						text = title,
						modifier = Modifier.semantics { heading() },
						style = MaterialTheme.typography.titleLarge,
					)
				}
				// Takes only what the buttons leave, so they stay on screen with long content
				Box(Modifier.weight(1f, fill = false)) {
					// Cursors and field outlines are ink, orange is kept for the confirm button
					val colors = MaterialTheme.colorScheme
					MaterialTheme(
						colorScheme = colors.copy(
							primary = colors.onSurface,
							// The dialog itself has this colour, so choices would have no visible edge
							surfaceContainerHigh = colors.surfaceContainerHighest,
						),
						content = content,
					)
				}
				FlowRow(
					modifier = Modifier.align(Alignment.End),
					horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					buttons()
				}
			}
		}
	}
}

/** [isPrimary] is for the button that confirms, at most one in a dialog. */
@Composable
fun DialogButton(
	title: String,
	onClick: () -> Unit,
	isPrimary: Boolean = false,
	isEnabled: Boolean = true,
) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = Corners(28.dp),
		color = when {
			// Every lighter tone would stand out from the grey dialog in the light theme
			!isEnabled -> Color.Transparent
			isPrimary -> colors.primary
			else -> colors.secondaryContainer
		},
		contentColor = when {
			!isEnabled -> colors.onSurfaceVariant
			isPrimary -> colors.onPrimary
			else -> colors.onSecondaryContainer
		},
		isEnabled = isEnabled,
	) {
		Box(
			modifier = Modifier
				.heightIn(min = 56.dp)
				.padding(horizontal = 24.dp),
			contentAlignment = Alignment.Center,
		) {
			Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
		}
	}
}
