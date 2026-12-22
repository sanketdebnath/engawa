package org.koitharu.kotatsu.explore.data

import org.koitharu.kotatsu.core.model.MangaSourceInfo

/**
 * What Explore shows about a source.
 *
 * @param lastUsedAt epoch milliseconds, or 0 if it was never opened
 * @param needsCheck the site asked for a Cloudflare check and has not been passed since
 */
data class SourceCard(
	val source: MangaSourceInfo,
	val covers: List<String>,
	val libraryCount: Int,
	val lastUsedAt: Long,
	val needsCheck: Boolean,
)
