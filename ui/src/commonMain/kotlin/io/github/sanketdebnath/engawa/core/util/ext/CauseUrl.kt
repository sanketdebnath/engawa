package io.github.sanketdebnath.engawa.core.util.ext

import coil3.network.HttpException
import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareBlockedException
import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareProtectedException
import io.github.sanketdebnath.engawa.core.exceptions.EmptyMangaException
import io.github.sanketdebnath.engawa.core.exceptions.InteractiveActionRequiredException
import io.github.sanketdebnath.engawa.core.exceptions.NoDataReceivedException
import io.github.sanketdebnath.engawa.core.exceptions.UnsupportedSourceException
import io.github.sanketdebnath.engawa.core.exceptions.WrapperIOException
import okhttp3.Response
import org.jsoup.HttpStatusException
import org.koitharu.kotatsu.parsers.exception.NotFoundException
import org.koitharu.kotatsu.parsers.exception.ParseException
import org.koitharu.kotatsu.parsers.exception.TooManyRequestExceptions

/** The page that did not load, for opening it in a browser. */
fun Throwable.getCauseUrl(): String? = when (this) {
	is ParseException -> url
	is NotFoundException -> url
	is TooManyRequestExceptions -> url
	is WrapperIOException -> cause.getCauseUrl()
	is NoDataReceivedException -> url
	is CloudFlareBlockedException -> url
	is CloudFlareProtectedException -> url
	is InteractiveActionRequiredException -> url
	is HttpStatusException -> url
	is UnsupportedSourceException -> manga?.publicUrl?.takeIf { it.isHttpUrl() }
	is EmptyMangaException -> manga.publicUrl.takeIf { it.isHttpUrl() }
	is HttpException -> (response.delegate as? Response)?.request?.url?.toString()
	else -> null
}
