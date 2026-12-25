package io.github.sanketdebnath.engawa.library.ui

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.inputmethod.EditorInfoCompat
import io.github.sanketdebnath.engawa.R

/** Takes the place of a list's header while its search field is open. */
@Composable
fun SearchHeader(
	initialQuery: String,
	hint: String,
	isIncognito: Boolean,
	onSearch: (String) -> Unit,
	onClose: () -> Unit,
	modifier: Modifier = Modifier,
) {
	var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
		mutableStateOf(TextFieldValue(initialQuery, TextRange(initialQuery.length)))
	}
	val focusRequester = remember { FocusRequester() }
	LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
	BackHandler(onBack = onClose)
	PrivateTextInput(isIncognito) {
		TextField(
			value = query,
			onValueChange = { query = it },
			modifier = modifier
				.fillMaxWidth()
				.padding(horizontal = 12.dp, vertical = 4.dp)
				.focusRequester(focusRequester),
			textStyle = MaterialTheme.typography.bodyLarge,
			placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
			leadingIcon = {
				HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = onClose)
			},
			trailingIcon = if (query.text.isNotEmpty()) {
				{
					HeaderButton(R.drawable.ic_close, stringResource(R.string.clear)) { query = TextFieldValue() }
				}
			} else {
				null
			},
			keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
			keyboardActions = KeyboardActions(onSearch = { onSearch(query.text) }),
			singleLine = true,
			shape = CircleShape,
			colors = searchFieldColors(),
		)
	}
}

@Composable
fun searchFieldColors() = TextFieldDefaults.colors(
	focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
	unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
	focusedIndicatorColor = Color.Transparent,
	unfocusedIndicatorColor = Color.Transparent,
	cursorColor = MaterialTheme.colorScheme.onSurface,
)

/** Asks the keyboard not to learn from what is typed in [content] while [isPrivate]. Compose has no option for it. */
@Composable
fun PrivateTextInput(isPrivate: Boolean, content: @Composable () -> Unit) {
	val interceptor = remember(isPrivate) {
		object : PlatformTextInputInterceptor {
			override suspend fun interceptStartInputMethod(
				request: PlatformTextInputMethodRequest,
				nextHandler: PlatformTextInputSession,
			): Nothing = nextHandler.startInputMethod(if (isPrivate) PrivateInputRequest(request) else request)
		}
	}
	InterceptPlatformTextInput(interceptor, content)
}

private class PrivateInputRequest(
	private val request: PlatformTextInputMethodRequest,
) : PlatformTextInputMethodRequest {

	override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
		val connection = request.createInputConnection(outAttributes)
		outAttributes.imeOptions = outAttributes.imeOptions or EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING
		return connection
	}
}
