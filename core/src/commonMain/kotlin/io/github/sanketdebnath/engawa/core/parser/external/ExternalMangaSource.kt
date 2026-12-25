package io.github.sanketdebnath.engawa.core.parser.external

import org.koitharu.kotatsu.parsers.model.MangaSource

data class ExternalMangaSource(
	val packageName: String,
	val authority: String,
) : MangaSource {

	override val name: String
		get() = "content:$packageName/$authority"

	/** The name that the plugin gives itself. Asking for it is slow, so it is kept after the first time. */
	var cachedName: String? = null
}
