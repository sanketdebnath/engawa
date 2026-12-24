package org.koitharu.kotatsu.scrobbling.common.ui.selector

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.koitharu.kotatsu.explore.ui.AddSourceColor
import org.koitharu.kotatsu.library.ui.CoverImage
import org.koitharu.kotatsu.library.ui.jacketLetter

/** A cover from a tracking website. It has no manga source, so it is loaded without source headers. */
@Composable
fun TrackerCover(url: String?, title: String, modifier: Modifier = Modifier) {
	val context = LocalContext.current
	val request = remember(url, context) {
		ImageRequest.Builder(context)
			.data(url)
			.crossfade(true)
			.build()
	}
	CoverImage(request, AddSourceColor, title.jacketLetter(), modifier)
}
