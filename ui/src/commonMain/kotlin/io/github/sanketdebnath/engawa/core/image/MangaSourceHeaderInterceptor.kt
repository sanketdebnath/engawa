package io.github.sanketdebnath.engawa.core.image

import coil3.intercept.Interceptor
import coil3.network.httpHeaders
import coil3.request.ImageResult
import io.github.sanketdebnath.engawa.core.model.unwrap
import io.github.sanketdebnath.engawa.core.network.CommonHeaders
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceKey
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** A picture of a website often arrives only with the headers of that website. */
class MangaSourceHeaderInterceptor : Interceptor {

	override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
		val mangaSource = chain.request.extras[mangaSourceKey]?.unwrap() as? ParserMangaSource ?: return chain.proceed()
		val request = chain.request
		val newHeaders = request.httpHeaders.newBuilder()
			.set(CommonHeaders.MANGA_SOURCE, mangaSource.name)
			.build()
		val newRequest = request.newBuilder()
			.httpHeaders(newHeaders)
			.build()
		return chain.withRequest(newRequest).proceed()
	}
}
