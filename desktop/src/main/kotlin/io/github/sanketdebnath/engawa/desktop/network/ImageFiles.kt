package io.github.sanketdebnath.engawa.desktop.network

import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import coil3.size.Size
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.toByteString
import okio.IOException
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.koitharu.kotatsu.parsers.model.MangaSource
import java.io.File

/** The whole picture at [url], which is an address or a path, as a PNG. */
suspend fun ImageLoader.loadPng(url: String, source: MangaSource): ByteArray {
	val request = imageRequest(url, source).newBuilder()
		.size(Size.ORIGINAL)
		// It may be far larger than what is shown
		.memoryCachePolicy(CachePolicy.DISABLED)
		.build()
	return when (val result = execute(request)) {
		is ErrorResult -> throw result.throwable
		is SuccessResult -> withContext(Dispatchers.Default) {
			val png = Image.makeFromBitmap(result.image.toBitmap()).use { it.encodeToData(EncodedImageFormat.PNG) }
			png?.use { it.bytes } ?: throw IOException("Cannot encode the picture")
		}
	}
}

/**
 * Copies a picture into [folder], because a website changes the addresses of its pages and a file can be moved.
 *
 * @return the path of the copy
 */
suspend fun ImageLoader.storeCover(url: String, source: MangaSource, folder: File): String {
	if (File(url).startsWith(folder)) {
		return url
	}
	val png = loadPng(url, source)
	return withContext(Dispatchers.IO) {
		folder.mkdirs()
		// Named after the content, or the image cache would still show the picture before
		val file = File(folder, "${png.toByteString().md5().hex()}.png")
		file.writeBytes(png)
		file.absolutePath
	}
}
