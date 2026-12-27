package io.github.sanketdebnath.engawa.core.util

import coil3.annotation.InternalCoilApi
import coil3.util.MimeTypeMap
import io.github.sanketdebnath.engawa.core.util.ext.MimeType
import io.github.sanketdebnath.engawa.core.util.ext.toMimeTypeOrNull
import org.jetbrains.annotations.Blocking
import org.koitharu.kotatsu.parsers.util.nullIfEmpty
import org.koitharu.kotatsu.parsers.util.removeSuffix
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.io.File

/** Files in downloads get their names from this. */
internal expect fun extensionOf(mimeType: String): String?

/** Null where the system cannot tell. */
internal expect fun probeContentType(file: File): String?

@OptIn(InternalCoilApi::class)
object MimeTypes {

	fun getMimeTypeFromExtension(fileName: String): MimeType? {
		return MimeTypeMap.getMimeTypeFromExtension(getNormalizedExtension(fileName) ?: return null)
			?.toMimeTypeOrNull()
	}

	fun getMimeTypeFromUrl(url: String): MimeType? {
		return MimeTypeMap.getMimeTypeFromUrl(url)?.toMimeTypeOrNull()
	}

	fun getExtension(mimeType: MimeType?): String? {
		return extensionOf(mimeType?.toString() ?: return null)?.nullIfEmpty()
	}

	@Blocking
	fun probeMimeType(file: File): MimeType? {
		runCatchingCancellable {
			probeContentType(file)?.toMimeTypeOrNull()
		}.getOrNull()?.let { return it }
		return getMimeTypeFromExtension(file.name)
	}

	fun getNormalizedExtension(name: String): String? = name
		.lowercase()
		.removeSuffix('~')
		.removeSuffix(".tmp")
		.substringAfterLast('.', "")
		.takeIf { it.length in 2..5 }
}
