package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.tracker.ui.debug.problemText

/** What has to be done before trying again, or 0 when trying again is all there is. */
@get:StringRes
internal val Throwable.requiredActionResId: Int
	get() = when (val action = ExceptionResolver.getResolveStringId(this)) {
		R.string.captcha_solve,
		R.string.sign_in,
		R.string._continue -> action

		// The other actions leave the search without fixing it
		else -> 0
	}

@Composable
internal fun failureText(error: Throwable?): String {
	// What can be done about it is on the button, so the message has to name the same thing
	if (error != null && error.requiredActionResId != 0) {
		return error.getDisplayMessage(LocalResources.current)
	}
	val problem = problemText(error?.toString())?.takeIf { it != R.string.problem_no_answer }
	return stringResource(problem ?: R.string.search_rest_shown)
}

@Composable
internal fun failureAction(error: Throwable?): String {
	val requiredAction = error?.requiredActionResId ?: 0
	return stringResource(if (requiredAction != 0) requiredAction else R.string.retry)
}
