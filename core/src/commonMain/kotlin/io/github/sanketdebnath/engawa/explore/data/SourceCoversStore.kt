package io.github.sanketdebnath.engawa.explore.data

import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

internal const val COVERS_PER_SOURCE = 3

/** A few covers from the last visit to each source, so that its card can show what is inside. */
internal class SourceCoversStore(private val store: KeyValueStore) {

	fun observe(): Flow<Map<String, List<String>>> = store.changes
		.onStart { emit(null) }
		.map {
			store.all.mapValues { (_, value) -> (value as? String)?.lines().orEmpty() }
		}

	fun save(source: MangaSource, manga: List<Manga>) {
		val covers = manga.mapNotNull { it.coverUrl?.takeIf(String::isNotBlank) }.distinct().take(COVERS_PER_SOURCE)
		if (covers.isNotEmpty()) {
			store.edit { putString(source.name, covers.joinToString("\n")) }
		}
	}
}
