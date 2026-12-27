package io.github.sanketdebnath.engawa.library.ui

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.core.view.inputmethod.EditorInfoCompat

/** Compose has no option for it. */
@Composable
actual fun PrivateTextInput(isPrivate: Boolean, content: @Composable () -> Unit) {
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
