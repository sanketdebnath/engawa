package io.github.sanketdebnath.engawa.reader.ui.config

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.DialogChoices
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import org.koitharu.kotatsu.parsers.config.ConfigKey
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.mapToArray
import org.koitharu.kotatsu.parsers.util.suspendlazy.getOrNull
import org.koitharu.kotatsu.parsers.util.suspendlazy.suspendLazy
import kotlin.coroutines.resume

class ImageServerDelegate(
	private val mangaRepositoryFactory: MangaRepository.Factory,
	private val mangaSource: MangaSource?,
) {

	private val repositoryLazy = suspendLazy {
		mangaRepositoryFactory.create(checkNotNull(mangaSource)) as ParserMangaRepository
	}

	suspend fun isAvailable() = withContext(Dispatchers.Default) {
		repositoryLazy.getOrNull()?.let { repository ->
			repository.getConfigKeys().any { it is ConfigKey.PreferredImageServer }
		} == true
	}

	suspend fun getValue(): String? = withContext(Dispatchers.Default) {
		repositoryLazy.getOrNull()?.let { repository ->
			val key = repository.getConfigKeys().firstNotNullOfOrNull { it as? ConfigKey.PreferredImageServer }
			if (key != null) {
				key.presetValues[repository.getConfig()[key]]
			} else {
				null
			}
		}
	}

	suspend fun showDialog(context: Context): Boolean {
		val repository = withContext(Dispatchers.Default) {
			repositoryLazy.getOrNull()
		} ?: return false
		val key = repository.getConfigKeys().firstNotNullOfOrNull {
			it as? ConfigKey.PreferredImageServer
		} ?: return false
		val entries = key.presetValues.values.mapToArray {
			it ?: context.getString(R.string.automatic)
		}
		val entryValues = key.presetValues.keys.toTypedArray()
		val config = repository.getConfig()
		val initialValue = config[key]
		var currentValue by mutableStateOf(initialValue)
		val changed = suspendCancellableCoroutine<Boolean> { cont ->
			val onCancel = { cont.resume(false) }
			val close = context.showDialog(
				title = context.getString(R.string.image_server),
				actions = listOf(
					DialogAction(context.getString(android.R.string.cancel), onClick = onCancel),
					DialogAction(context.getString(android.R.string.ok), isPrimary = true) {
						if (currentValue != initialValue) {
							config[key] = currentValue
							cont.resume(true)
						} else {
							cont.resume(false)
						}
					},
				),
				onCancel = onCancel,
			) {
				DialogChoices(entries.toList(), entryValues.indexOf(currentValue)) {
					currentValue = entryValues[it]
				}
			}
			cont.invokeOnCancellation {
				close()
			}
		}
		if (changed) {
			repository.invalidateCache()
		}
		return changed
	}
}
