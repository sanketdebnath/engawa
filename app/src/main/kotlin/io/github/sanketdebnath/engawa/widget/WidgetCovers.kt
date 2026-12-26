package io.github.sanketdebnath.engawa.widget

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import dagger.Lazy
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.getDrawableOrThrow
import io.github.sanketdebnath.engawa.core.util.ext.mangaExtra
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koitharu.kotatsu.parsers.model.Manga

private const val NETWORK_TIME = 6_000L

/**
 * Loads covers for the rows of a widget.
 *
 * Android asks for all rows one after another and shows none of them before the last one is there. A website that does
 * not answer would keep the whole widget empty for minutes, so all covers share [NETWORK_TIME]. After that only those
 * that are already on the device are used, and the others follow with the next update.
 */
class WidgetCovers(
	private val context: Context,
	private val imageLoader: Lazy<ImageLoader>,
	private vararg val transformations: Transformation,
) {

	private val size = Size(
		context.resources.getDimensionPixelSize(R.dimen.widget_cover_width),
		context.resources.getDimensionPixelSize(R.dimen.widget_cover_height),
	)
	private var networkDeadline = 0L

	fun onDataSetChanged() {
		networkDeadline = SystemClock.elapsedRealtime() + NETWORK_TIME
	}

	/** Null when there is no cover in time. */
	fun load(manga: Manga): Bitmap? = runCatching {
		runBlocking {
			// Where the network is slow, a cover from the cache still has to come through
			cover(manga, CachePolicy.DISABLED).getOrNull() ?: run {
				val timeLeft = networkDeadline - SystemClock.elapsedRealtime()
				withTimeout(timeLeft) { cover(manga, CachePolicy.ENABLED).getOrThrow() }
			}
		}
	}.getOrNull()

	private suspend fun cover(manga: Manga, network: CachePolicy): Result<Bitmap> {
		val result = imageLoader.get().execute(
			ImageRequest.Builder(context)
				.data(manga.coverUrl)
				.size(size)
				.mangaExtra(manga)
				.networkCachePolicy(network)
				.transformations(*transformations)
				.build(),
		)
		return runCatching { result.getDrawableOrThrow().toBitmap() }
	}
}
