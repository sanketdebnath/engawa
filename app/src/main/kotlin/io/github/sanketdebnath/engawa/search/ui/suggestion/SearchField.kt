package io.github.sanketdebnath.engawa.search.ui.suggestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.PrivateTextInput
import io.github.sanketdebnath.engawa.library.ui.searchFieldColors

/**
 * @param onVoiceInput null when the device cannot listen
 * @param isGrid null hides the button that switches between cards and the grid
 */
@Composable
fun SearchField(
	value: TextFieldValue,
	onValueChange: (TextFieldValue) -> Unit,
	isIncognito: Boolean,
	focusRequester: FocusRequester,
	onSubmit: () -> Unit,
	onClose: () -> Unit,
	onVoiceInput: (() -> Unit)?,
	isGrid: Boolean?,
	onGridToggle: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp, vertical = 4.dp),
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		PrivateTextInput(isIncognito) {
			TextField(
				value = value,
				onValueChange = onValueChange,
				modifier = Modifier
					.weight(1f)
					.focusRequester(focusRequester),
				textStyle = MaterialTheme.typography.bodyLarge,
				placeholder = {
					Text(stringResource(R.string.search_manga), maxLines = 1, overflow = TextOverflow.Ellipsis)
				},
				leadingIcon = {
					HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.search_close), onClick = onClose)
				},
				trailingIcon = when {
					value.text.isNotEmpty() -> {
						{
							HeaderButton(R.drawable.ic_close, stringResource(R.string.clear)) {
								onValueChange(TextFieldValue())
							}
						}
					}

					onVoiceInput != null -> {
						{
							HeaderButton(
								icon = R.drawable.ic_voice_input,
								label = stringResource(R.string.voice_search),
								onClick = onVoiceInput,
							)
						}
					}

					else -> null
				},
				keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
				keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
				singleLine = true,
				shape = CircleShape,
				colors = searchFieldColors(),
			)
		}
		if (isGrid != null) {
			PressableSurface(
				onClick = onGridToggle,
				corners = Corners(28.dp),
				color = MaterialTheme.colorScheme.surfaceContainerHigh,
				modifier = Modifier.size(56.dp),
			) {
				Box(contentAlignment = Alignment.Center) {
					Icon(
						painter = painterResource(if (isGrid) R.drawable.ic_view_carousel else R.drawable.ic_grid),
						contentDescription = stringResource(
							if (isGrid) R.string.deck_show_cards else R.string.deck_show_grid,
						),
					)
				}
			}
		}
	}
}
