package io.github.sanketdebnath.engawa.list.ui.model

import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayIcon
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

fun Throwable.toErrorState(canRetry: Boolean = true, secondaryAction: StringResource? = null) = ErrorState(
	exception = this,
	icon = displayIcon(),
	canRetry = canRetry,
	buttonText = resolveText(),
	secondaryButtonText = secondaryAction,
)

private fun Throwable.resolveText() = when (ExceptionResolver.getResolveStringId(this)) {
	R.string.captcha_solve -> Res.string.captcha_solve
	R.string.sign_in -> Res.string.sign_in
	R.string.open_in_browser -> Res.string.open_in_browser
	R.string.alternatives -> Res.string.alternatives
	R.string.settings -> Res.string.settings
	R.string._continue -> Res.string._continue
	else -> Res.string.try_again
}

private fun Throwable.displayIcon() = when (getDisplayIcon()) {
	R.drawable.ic_auth_key_large -> Res.drawable.ic_auth_key_large
	R.drawable.ic_bot_large -> Res.drawable.ic_bot_large
	R.drawable.ic_plug_large -> Res.drawable.ic_plug_large
	R.drawable.ic_denied_large -> Res.drawable.ic_denied_large
	R.drawable.ic_interaction_large -> Res.drawable.ic_interaction_large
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
