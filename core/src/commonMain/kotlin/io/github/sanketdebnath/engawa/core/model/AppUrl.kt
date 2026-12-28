package io.github.sanketdebnath.engawa.core.model

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.koitharu.kotatsu.parsers.model.Manga

/** A link that opens the manga in the Android app. */
val Manga.appUrl: String
	get() = "https://kotatsu.app/manga".toHttpUrl()
		.newBuilder()
		.addQueryParameter("source", source.name)
		.addQueryParameter("name", title)
		.addQueryParameter("url", url)
		.toString()
