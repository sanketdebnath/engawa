package org.koitharu.kotatsu.scrobbling.common.ui.selector

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.koitharu.kotatsu.core.ui.compose.LocalCoverLoader

/** A cover from a tracking website. It has no manga source, so it is loaded without source headers. */
@Composable
fun TrackerCover(url: String?, modifier: Modifier = Modifier) {
	val context = LocalContext.current
	val request = remember(url, context) {
		ImageRequest.Builder(context)
			.data(url)
			.crossfade(true)
			.build()
	}
	AsyncImage(
		model = request,
		contentDescription = null,
		imageLoader = LocalCoverLoader.current,
		modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
		contentScale = ContentScale.Crop,
	)
}
