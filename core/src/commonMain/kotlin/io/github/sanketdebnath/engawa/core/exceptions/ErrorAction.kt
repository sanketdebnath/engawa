package io.github.sanketdebnath.engawa.core.exceptions

import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl
import io.github.sanketdebnath.engawa.details.ui.pager.EmptyMangaReason
import io.github.sanketdebnath.engawa.scrobbling.common.domain.ScrobblerAuthRequiredException
import org.koitharu.kotatsu.parsers.exception.AuthRequiredException
import org.koitharu.kotatsu.parsers.exception.NotFoundException

/** What the reader can do about an error, besides trying again. */
enum class ErrorAction {
	SOLVE_CAPTCHA,
	SIGN_IN,
	OPEN_IN_BROWSER,
	FIND_ALTERNATIVES,
	OPEN_SETTINGS,
	CONTINUE,
}

fun Throwable.errorAction(): ErrorAction? = when (this) {
	is CloudFlareProtectedException -> ErrorAction.SOLVE_CAPTCHA
	is ScrobblerAuthRequiredException,
	is AuthRequiredException -> ErrorAction.SIGN_IN

	is NotFoundException -> ErrorAction.OPEN_IN_BROWSER.takeIf { url.isHttpUrl() }
	is UnsupportedSourceException -> ErrorAction.FIND_ALTERNATIVES.takeIf { manga != null }
	is ProxyConfigException -> ErrorAction.OPEN_SETTINGS
	is InteractiveActionRequiredException -> ErrorAction.CONTINUE
	is EmptyMangaException -> when (reason) {
		EmptyMangaReason.RESTRICTED -> ErrorAction.OPEN_IN_BROWSER.takeIf { manga.publicUrl.isHttpUrl() }
		EmptyMangaReason.NO_CHAPTERS -> ErrorAction.FIND_ALTERNATIVES
		EmptyMangaReason.LOADING_ERROR, null -> null
	}

	else -> null
}
