package io.github.sanketdebnath.engawa.favourites.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.library.ui.CoverImage
import io.github.sanketdebnath.engawa.library.ui.jacketLetter

private const val SIDE_TILT = 11f

/**
 * Up to three covers fanned out. Covers in one category come from different sources,
 * so each one is loaded with its own.
 *
 * @param coverRatio width of a cover divided by its height
 * @param sideDrop how far the two side covers hang below the middle one
 */
@Composable
internal fun CoverFan(covers: List<Cover>, coverWidth: Dp, coverRatio: Float, sideDrop: Dp, cornerRadius: Dp) {
	val sideShift = coverWidth * 0.48f
	val cover = Modifier
		.size(coverWidth, coverWidth / coverRatio)
		.clip(RoundedCornerShape(cornerRadius))
		.background(MaterialTheme.colorScheme.secondaryContainer)
	Box(contentAlignment = Alignment.Center) {
		covers.getOrNull(1)?.let {
			PlainCover(it, Modifier.offset(-sideShift, sideDrop).rotate(-SIDE_TILT).then(cover), hasLetter = false)
		}
		covers.getOrNull(2)?.let {
			PlainCover(it, Modifier.offset(sideShift, sideDrop).rotate(SIDE_TILT).then(cover), hasLetter = false)
		}
		covers.firstOrNull()?.let { PlainCover(it, cover) }
	}
}

/**
 * A cover of a manga that is not known otherwise.
 *
 * @param hasLetter false where another cover would hide half of the letter that stands in for a missing picture
 */
@Composable
internal fun PlainCover(cover: Cover, modifier: Modifier, hasLetter: Boolean = true) {
	val context = LocalContext.current
	val request = remember(cover) {
		ImageRequest.Builder(context)
			.data(cover.url)
			.mangaSourceExtra(cover.mangaSource)
			.crossfade(true)
			.build()
	}
	val source = cover.mangaSource
	val letter = if (hasLetter) source.getTitle(context).jacketLetter() else ""
	CoverImage(request, source.cardColor(), letter, modifier)
}
