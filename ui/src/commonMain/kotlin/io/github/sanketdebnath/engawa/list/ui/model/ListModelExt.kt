package io.github.sanketdebnath.engawa.list.ui.model

import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareBlockedException
import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareProtectedException
import io.github.sanketdebnath.engawa.core.exceptions.ErrorAction
import io.github.sanketdebnath.engawa.core.exceptions.InteractiveActionRequiredException
import io.github.sanketdebnath.engawa.core.exceptions.errorAction
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources._continue
import io.github.sanketdebnath.engawa.ui.resources.alternatives
import io.github.sanketdebnath.engawa.ui.resources.captcha_solve
import io.github.sanketdebnath.engawa.ui.resources.ic_auth_key_large
import io.github.sanketdebnath.engawa.ui.resources.ic_bot_large
import io.github.sanketdebnath.engawa.ui.resources.ic_denied_large
import io.github.sanketdebnath.engawa.ui.resources.ic_error_large
import io.github.sanketdebnath.engawa.ui.resources.ic_interaction_large
import io.github.sanketdebnath.engawa.ui.resources.ic_plug_large
import io.github.sanketdebnath.engawa.ui.resources.open_in_browser
import io.github.sanketdebnath.engawa.ui.resources.settings
import io.github.sanketdebnath.engawa.ui.resources.sign_in
import io.github.sanketdebnath.engawa.ui.resources.try_again
import org.jetbrains.compose.resources.StringResource
import org.koitharu.kotatsu.parsers.exception.AuthRequiredException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.ProtocolException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

fun Throwable.toErrorState(canRetry: Boolean = true, secondaryAction: StringResource? = null) = ErrorState(
	exception = this,
	icon = displayIcon(),
	canRetry = canRetry,
	buttonText = errorAction()?.text ?: Res.string.try_again,
	secondaryButtonText = secondaryAction,
)

val ErrorAction.text: StringResource
	get() = when (this) {
		ErrorAction.SOLVE_CAPTCHA -> Res.string.captcha_solve
		ErrorAction.SIGN_IN -> Res.string.sign_in
		ErrorAction.OPEN_IN_BROWSER -> Res.string.open_in_browser
		ErrorAction.FIND_ALTERNATIVES -> Res.string.alternatives
		ErrorAction.OPEN_SETTINGS -> Res.string.settings
		ErrorAction.CONTINUE -> Res.string._continue
	}

private fun Throwable.displayIcon() = when (this) {
	is AuthRequiredException -> Res.drawable.ic_auth_key_large
	is CloudFlareProtectedException -> Res.drawable.ic_bot_large
	is UnknownHostException,
	is SocketTimeoutException,
	is ConnectException,
	is NoRouteToHostException,
	is ProtocolException -> Res.drawable.ic_plug_large

	is CloudFlareBlockedException -> Res.drawable.ic_denied_large
	is InteractiveActionRequiredException -> Res.drawable.ic_interaction_large
	else -> Res.drawable.ic_error_large
}

fun Throwable.toErrorFooter() = ErrorFooter(
	exception = this,
)

operator fun ListModel.plus(list: List<ListModel>): List<ListModel> {
	val result = ArrayList<ListModel>(list.size + 1)
	result.add(this)
	result.addAll(list)
	return result
}

operator fun ListModel.plus(other: ListModel): List<ListModel> = listOf(this, other)
