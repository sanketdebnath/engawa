package io.github.sanketdebnath.engawa.settings.protect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import com.google.android.material.R as materialR

/**
 * A text field of the sign in and lock forms. The label and the messages belong to the field itself,
 * so that screen readers name it. A secret value is never written to saved state by this field.
 */
@Composable
fun FormField(
	label: String,
	value: String,
	onValueChange: (String) -> Unit,
	modifier: Modifier = Modifier,
	support: String? = null,
	error: String? = null,
	isEnabled: Boolean = true,
	isSecret: Boolean = false,
	keyboardType: KeyboardType = if (isSecret) KeyboardType.Password else KeyboardType.Text,
	imeAction: ImeAction = ImeAction.Done,
	onImeAction: (() -> Unit)? = null,
	capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
	containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
	placeholder: String? = null,
) {
	val colors = MaterialTheme.colorScheme
	var isRevealed by remember { mutableStateOf(false) }
	BasicTextField(
		value = value,
		onValueChange = onValueChange,
		modifier = modifier.fillMaxWidth(),
		enabled = isEnabled,
		singleLine = true,
		textStyle = MaterialTheme.typography.bodyLarge.copy(
			color = if (isEnabled) colors.onSurface else colors.onSurface.copy(alpha = DISABLED_ALPHA),
		),
		keyboardOptions = KeyboardOptions(
			capitalization = capitalization,
			autoCorrectEnabled = false,
			keyboardType = keyboardType,
			imeAction = imeAction,
		),
		keyboardActions = if (onImeAction == null) {
			KeyboardActions.Default
		} else {
			KeyboardActions(onDone = { onImeAction() }, onNext = { onImeAction() })
		},
		visualTransformation = if (isSecret && !isRevealed) {
			PasswordVisualTransformation()
		} else {
			VisualTransformation.None
		},
		cursorBrush = SolidColor(colors.onSurface),
		decorationBox = { input ->
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(label, style = MaterialTheme.typography.labelMedium)
				Row(
					modifier = Modifier
						.fillMaxWidth()
						.heightIn(min = 56.dp)
						.background(containerColor, RoundedCornerShape(18.dp))
						.padding(start = 18.dp, end = 4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Box(
						Modifier
							.weight(1f)
							.padding(vertical = 8.dp),
					) {
						if (value.isEmpty() && placeholder != null) {
							Text(
								text = placeholder,
								style = MaterialTheme.typography.bodyLarge,
								color = colors.onSurfaceVariant,
							)
						}
						input()
					}
					if (isSecret && value.isNotEmpty()) {
						HeaderButton(
							icon = if (isRevealed) R.drawable.ic_eye_off else R.drawable.ic_eye,
							label = stringResource(materialR.string.password_toggle_content_description),
							isActive = isRevealed,
						) { isRevealed = !isRevealed }
					}
				}
				val message = error ?: support
				if (message != null) {
					Text(
						text = message,
						style = MaterialTheme.typography.bodyMedium,
						color = if (error != null) colors.error else colors.onSurfaceVariant,
					)
				}
			}
		},
	)
}
