package io.github.sanketdebnath.engawa.desktop.network

import coil3.ImageLoader
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import io.github.sanketdebnath.engawa.local.data.ArchiveEntry
import io.github.sanketdebnath.engawa.local.data.archiveEntryOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okio.Path.Companion.toOkioPath
import okio.Path.Companion.toPath
import okio.openZip

/** Shows pictures out of a .cbz or .zip file without unpacking it. */
class ArchiveImages(private val entry: ArchiveEntry, private val options: Options) : Fetcher {

	override suspend fun fetch(): FetchResult = runInterruptible(Dispatchers.IO) {
		val files = options.fileSystem.openZip(entry.archive.toOkioPath())
		SourceFetchResult(
			source = ImageSource(entry.path.toPath(), files),
			mimeType = null,
			dataSource = DataSource.DISK,
		)
	}

	object Factory : Fetcher.Factory<Uri> {

		override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? =
			archiveEntryOf(data.toString())?.let { ArchiveImages(it, options) }
	}
}
