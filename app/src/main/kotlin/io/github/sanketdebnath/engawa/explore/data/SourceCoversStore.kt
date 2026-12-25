package io.github.sanketdebnath.engawa.explore.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import io.github.sanketdebnath.engawa.core.util.ext.observeChanges
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

internal const val COVERS_PER_SOURCE = 3

/** A few covers from the last visit to each source, so that its card can show what is inside. */
class SourceCoversStore(context: Context) {

	// Listed in backup_rules.xml and backup_content.xml, which keep browsing traces out of backups
	private val prefs = context.getSharedPreferences("_source_covers", Context.MODE_PRIVATE)

	fun observe(): Flow<Map<String, List<String>>> = prefs.observeChanges()
		.onStart { emit(null) }
		.map {
			prefs.all.mapValues { (_, value) -> (value as? String)?.lines().orEmpty() }
		}

	fun save(source: MangaSource, manga: List<Manga>) {
		val covers = manga.mapNotNull { it.coverUrl?.takeIf(String::isNotBlank) }.distinct().take(COVERS_PER_SOURCE)
		if (covers.isNotEmpty()) {
			prefs.edit { putString(source.name, covers.joinToString("\n")) }
		}
	}
}
