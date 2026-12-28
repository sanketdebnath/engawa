package io.github.sanketdebnath.engawa.settings.override

import android.content.Context
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.util.MimeTypes
import io.github.sanketdebnath.engawa.core.util.ext.isFileUri
import io.github.sanketdebnath.engawa.core.util.ext.openSource
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.core.util.ext.toMimeTypeOrNull
import io.github.sanketdebnath.engawa.core.util.ext.toUriOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.sink
import org.koitharu.kotatsu.parsers.util.md5
import java.io.File
import javax.inject.Inject

private const val DIR_COVERS = "covers"

@HiltViewModel
class OverrideConfigHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	@ApplicationContext context: Context,
	dataRepository: MangaDataRepository,
) : OverrideConfigViewModel(
	manga = savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga,
	dataRepository = dataRepository,
	storeCover = context::storeCover,
)

/** The app that a picture comes from may take it away again, so it is copied. */
private suspend fun Context.storeCover(url: String): String {
	val uri = url.toUriOrNull()
	if (uri == null || uri.isFileUri()) {
		return url
	}
	val cacheDir = getExternalFilesDir(DIR_COVERS) ?: return url
	val cr = contentResolver
	val ext = cr.getType(uri)?.toMimeTypeOrNull()?.let {
		MimeTypes.getExtension(it)
	}
	val fileName = buildString {
		append(url.md5())
		if (!ext.isNullOrEmpty()) {
			append('.')
			append(ext)
		}
	}
	return withContext(Dispatchers.IO) {
		val dest = File(cacheDir, fileName)
		cr.openSource(uri).use { source ->
			dest.sink().buffer().use { sink ->
				sink.writeAll(source)
			}
		}
		dest
	}.toUri().toString()
}
