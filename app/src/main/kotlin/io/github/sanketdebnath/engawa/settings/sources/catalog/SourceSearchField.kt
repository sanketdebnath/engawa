package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.PrivateTextInput
import io.github.sanketdebnath.engawa.library.ui.searchFieldColors

@Composable
fun SourceSearchField(
	text: String,
	label: String,
	isIncognito: Boolean,
	onChange: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	val focusManager = LocalFocusManager.current
	PrivateTextInput(isIncognito) {
		TextField(
			value = text,
			onValueChange = onChange,
			modifier = modifier
				.fillMaxWidth()
				.semantics { contentDescription = label },
			textStyle = MaterialTheme.typography.bodyLarge,
			placeholder = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
			leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
			trailingIcon = if (text.isNotEmpty()) {
				{ HeaderButton(R.drawable.ic_close, stringResource(R.string.clear)) { onChange("") } }
			} else {
				null
			},
			keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
			keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
			singleLine = true,
			shape = RoundedCornerShape(18.dp),
			colors = searchFieldColors(),
		)
	}
}
