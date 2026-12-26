package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.core.ui.compose.BACKDROP_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.ui.compose.backdropFilter
import io.github.sanketdebnath.engawa.core.ui.compose.fadeIntoNeighbours
import io.github.sanketdebnath.engawa.core.util.ext.mangaExtra
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga

private const val BACKDROP_PIXELS = 24

/** A cover without a description, because every place that shows one also names the manga. */
@Composable
fun Cover(
	item: MangaListModel,
	modifier: Modifier = Modifier,
	showTitleOnError: Boolean = true,
) = Cover(item.manga, item.coverUrl, modifier, item.title.takeIf { showTitleOnError })

/** @param titleOnError shown in place of a cover that cannot be loaded */
@Composable
fun Cover(
	manga: Manga,
	coverUrl: String?,
	modifier: Modifier = Modifier,
	titleOnError: String? = null,
) {
	val context = LocalContext.current
	val request = remember(manga.id, coverUrl) {
		ImageRequest.Builder(context)
			.data(coverUrl)
			.mangaExtra(manga)
			.crossfade(true)
			.build()
	}
	CoverImage(request, manga.source.cardColor(), manga.title.jacketLetter(), modifier, titleOnError)
}

/**
 * Tints the ground with the current cover. The cover is decoded at a few pixels and stretched, which already
 * softens it on versions without blur and leaves the blur almost nothing to do elsewhere.
 */
@Composable
fun CoverBackdrop(item: MangaListModel?, modifier: Modifier = Modifier) =
	CoverBackdrop(item?.manga, item?.coverUrl, modifier)

@Composable
fun CoverBackdrop(manga: Manga?, coverUrl: String?, modifier: Modifier = Modifier) {
	val context = LocalContext.current
	Crossfade(
		targetState = coverUrl,
		modifier = modifier
			.fadeIntoNeighbours()
			.alpha(BACKDROP_ALPHA),
		animationSpec = tween(durationMillis = 400),
		label = "backdrop",
	) { targetUrl ->
		if (targetUrl != null && manga != null) {
			// The cover that fades out keeps the request it was made with
			val request = remember(targetUrl) {
				ImageRequest.Builder(context)
					.data(targetUrl)
					.mangaExtra(manga)
					.size(BACKDROP_PIXELS)
					.build()
			}
			var isFailed by remember(targetUrl) { mutableStateOf(false) }
			AsyncImage(
				model = request,
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier
					.fillMaxSize()
					// Same colour as the jacket that stands in for the cover
					.background(if (isFailed) manga.source.cardColor() else Color.Transparent)
					.blur(48.dp),
				contentScale = ContentScale.Crop,
				colorFilter = backdropFilter(),
				onError = { isFailed = true },
			)
		}
	}
}
