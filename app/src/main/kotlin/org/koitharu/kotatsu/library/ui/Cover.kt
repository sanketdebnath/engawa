package org.koitharu.kotatsu.library.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.koitharu.kotatsu.core.ui.compose.LocalCoverLoader
import org.koitharu.kotatsu.core.util.ext.mangaExtra
import org.koitharu.kotatsu.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga

private const val BACKDROP_ALPHA = 0.42f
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
	var isFailed by remember(coverUrl) { mutableStateOf(false) }
	val request = remember(manga.id, coverUrl) {
		ImageRequest.Builder(context)
			.data(coverUrl)
			.mangaExtra(manga)
			.crossfade(true)
			.build()
	}
	Box(
		modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
		contentAlignment = Alignment.Center,
	) {
		AsyncImage(
			model = request,
			contentDescription = null,
			imageLoader = LocalCoverLoader.current,
			modifier = Modifier.fillMaxSize(),
			contentScale = ContentScale.Crop,
			onError = { isFailed = true },
			onSuccess = { isFailed = false },
		)
		if (isFailed && titleOnError == null) {
			// Small covers have no room for a title, but an empty box looks broken
			Text(
				text = manga.title.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
				modifier = Modifier.clearAndSetSemantics { },
				style = MaterialTheme.typography.titleLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		} else if (isFailed && titleOnError != null) {
			Text(
				text = titleOnError,
				modifier = Modifier.padding(16.dp),
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
				maxLines = 5,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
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
		modifier = modifier.alpha(BACKDROP_ALPHA),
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
			AsyncImage(
				model = request,
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier
					.fillMaxSize()
					.blur(48.dp),
				contentScale = ContentScale.Crop,
			)
		}
	}
}
