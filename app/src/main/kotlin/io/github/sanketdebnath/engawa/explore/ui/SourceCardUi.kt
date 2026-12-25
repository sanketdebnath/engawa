package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getLocale
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.ui.compose.asFixedText
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.library.ui.CoverImage
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val SIDE_TILT = 11f
private const val COVER_RATIO = 142f / 203f

/** Fixed colours from the design. White text is readable on each of them. */
private val SourceColors = listOf(
	Color(0xFF8A3C1F),
	Color(0xFF1D6B4D),
	Color(0xFF7A1F33),
	Color(0xFF2B4F86),
	Color(0xFF8A5A12),
	Color(0xFF5A3F8A),
	Color(0xFF2C6480),
	Color(0xFF4D6B2A),
)

val AddSourceColor = Color(0xFF4A4236)

/** The same source always gets the same colour. */
fun MangaSource.cardColor(): Color = SourceColors[name.hashCode().mod(SourceColors.size)]

@Composable
internal fun MangaSource.languageName(): String =
	getLocale()?.getDisplayName(LocalContext.current) ?: stringResource(R.string.catalogue_many_languages)

/** Up to three covers from the source, fanned out. The first one lies on top. */
@Composable
fun FannedCovers(source: MangaSource, covers: List<String>, coverWidth: Dp, modifier: Modifier = Modifier) {
	val sideShift = coverWidth * 0.48f
	val lift = coverWidth * 0.1f
	Box(modifier, contentAlignment = Alignment.Center) {
		covers.getOrNull(1)?.let {
			FannedCover(source, it, coverWidth, Modifier.offset(-sideShift, lift).rotate(-SIDE_TILT))
		}
		covers.getOrNull(2)?.let {
			FannedCover(source, it, coverWidth, Modifier.offset(sideShift, lift).rotate(SIDE_TILT))
		}
		covers.firstOrNull()?.let {
			FannedCover(source, it, coverWidth, Modifier.shadow(12.dp, RoundedCornerShape(coverWidth * 0.148f)))
		}
	}
}

@Composable
private fun FannedCover(source: MangaSource, url: String, width: Dp, modifier: Modifier) {
	val context = LocalContext.current
	val request = remember(source.name, url) {
		ImageRequest.Builder(context)
			.data(url)
			.mangaSourceExtra(source)
			.crossfade(true)
			.build()
	}
	CoverImage(
		request = request,
		// The card behind has the colour of the source already
		jacketColor = lerp(source.cardColor(), Color.Black, 0.35f),
		// The mark of the source is on the card, so a letter would only repeat it
		letter = "",
		modifier = modifier
			.size(width, width / COVER_RATIO)
			.clip(RoundedCornerShape(width * 0.148f)),
	)
}

/**
 * More than one letter, because so many sources start alike: MangaFire is MFi and MangaFreak is MFr. A name without a
 * second word gives its first two letters.
 */
internal fun sourceInitials(title: String): String {
	// What follows in brackets is the language
	val name = title.substringBefore(" (").trim()
	val first = name.indexOfFirst { it.isLetterOrDigit() }
	if (first < 0) {
		return ""
	}
	val afterSpace = (first + 1 until name.length).find { name[it].isLetterOrDigit() && name[it - 1] == ' ' }
	val afterSmallLetter = (first + 1 until name.length).find {
		name[it].isUpperCase() && (name[it - 1].isLowerCase() || name[it - 1].isDigit())
	}
	val second = afterSpace ?: afterSmallLetter
	val smallLetter = name.getOrNull((second ?: first) + 1)?.takeIf { it.isLetterOrDigit() }
	return name[first].uppercase() + second?.let { name[it].uppercase() }.orEmpty() + smallLetter?.lowercase().orEmpty()
}

/** The initials of the source on its colour, for places too small for covers. */
@Composable
fun SourceMark(
	source: MangaSource,
	size: Dp,
	modifier: Modifier = Modifier,
	background: Color = source.cardColor(),
	textColor: Color = Color.White,
) {
	val title = source.getTitle(LocalContext.current)
	Box(
		modifier = modifier
			.size(size)
			.clip(RoundedCornerShape(size * 0.37f))
			.background(background),
		contentAlignment = Alignment.Center,
	) {
		Text(
			text = sourceInitials(title),
			style = MaterialTheme.typography.titleLarge.copy(fontSize = (size * 0.34f).asFixedText()),
			color = textColor,
			softWrap = false,
		)
	}
}
