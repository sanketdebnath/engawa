package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

/** @param onClear null while there is nothing to clear or close */
@Composable
fun SheetSearchField(
	query: String,
	hint: String,
	clearLabel: String,
	onQueryChange: (String) -> Unit,
	onClear: (() -> Unit)?,
	modifier: Modifier = Modifier,
	onSubmit: () -> Unit = {},
) {
	val colors = MaterialTheme.colorScheme
	val focusManager = LocalFocusManager.current
	TextField(
		value = query,
		onValueChange = onQueryChange,
		modifier = modifier.fillMaxWidth(),
		placeholder = { Text(hint) },
		leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
		trailingIcon = onClear?.let { { HeaderButton(R.drawable.ic_close, clearLabel, onClick = it) } },
		keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
		keyboardActions = KeyboardActions(
			onSearch = {
				focusManager.clearFocus()
				onSubmit()
			},
		),
		singleLine = true,
		shape = CircleShape,
		colors = TextFieldDefaults.colors(
			focusedContainerColor = colors.surfaceContainerHigh,
			unfocusedContainerColor = colors.surfaceContainerHigh,
			focusedIndicatorColor = Color.Transparent,
			unfocusedIndicatorColor = Color.Transparent,
			cursorColor = colors.onSurface,
		),
	)
}
