package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.ui.compose.keepWordsWhole
import io.github.sanketdebnath.engawa.ui.resources.cover_retry
import io.github.sanketdebnath.engawa.ui.resources.ic_retry
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private val TitleMinWidth = 84.dp
private val LargeMinWidth = 200.dp
const val INK_ALPHA = 0.1f

/** Pictures that come from the cache or a quick site are there before this, and show no jacket at all. */
private const val SLOW_MILLIS = 700L

private enum class CoverState { LOADING, SLOW, FAILED, SHOWN }

/** The picture of [request], with a [CoverJacket] in its place for as long as it is missing. */
@Composable
fun CoverImage(
	request: ImageRequest,
	jacketColor: Color,
	letter: String,
	modifier: Modifier = Modifier,
	title: String? = null,
	hasRetry: Boolean = true,
) {
	var attempt by remember(request) { mutableIntStateOf(0) }
	var state by remember(request, attempt) { mutableStateOf(CoverState.LOADING) }
	LaunchedEffect(request, attempt) {
		delay(SLOW_MILLIS)
		if (state == CoverState.LOADING) {
			state = CoverState.SLOW
		}
	}
	Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
		// The same request is not sent again unless the image is a new one
		key(attempt) {
			AsyncImage(
				model = request,
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier.fillMaxSize(),
				contentScale = ContentScale.Crop,
				onError = { state = CoverState.FAILED },
				onSuccess = { state = CoverState.SHOWN },
			)
		}
		if (state == CoverState.SLOW || state == CoverState.FAILED) {
			val canRetry = hasRetry && state == CoverState.FAILED && (request.data as? String)?.isNotEmpty() == true
			CoverJacket(
				color = jacketColor,
				letter = letter,
				title = title,
				onRetry = if (canRetry) ({ attempt++ }) else null,
			)
		}
	}
}

/**
 * Stands in for a cover that is slow or cannot be loaded. It looks like a plain book jacket in the colour of
 * the source, so that a site that blocks its pictures does not leave a row of empty boxes.
 *
 * @param title null where the name is written next to the cover, which leaves only its first letter
 * @param onRetry null while the cover is still loading, or when there is no address to try
 */
@Composable
internal fun CoverJacket(
	color: Color,
	letter: String,
	modifier: Modifier = Modifier,
	title: String? = null,
	onRetry: (() -> Unit)? = null,
) = BoxWithConstraints(
	modifier
		.fillMaxSize()
		.background(color)
		.clipToBounds(),
) {
	val width = maxWidth
	val isLarge = width >= LargeMinWidth
	if (title == null || width < TitleMinWidth) {
		JacketLetter(letter, width * 0.5f, Color.White, Modifier.align(Alignment.Center))
		return@BoxWithConstraints
	}
	JacketLetter(
		letter = letter,
		size = width * 0.95f,
		color = Color.White.copy(alpha = INK_ALPHA),
		// Runs off the corner, like large type on a printed cover
		modifier = Modifier
			.align(Alignment.BottomEnd)
			.offset(x = width * 0.1f, y = width * 0.22f),
	)
	val style = (if (isLarge) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleSmall)
		.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph)
	Text(
		text = title,
		modifier = Modifier.padding(if (isLarge) 26.dp else 12.dp),
		autoSize = keepWordsWhole(style),
		style = style,
		color = Color.White,
		maxLines = if (isLarge) 6 else 4,
		overflow = TextOverflow.Ellipsis,
	)
	if (isLarge && onRetry != null) {
		Box(
			Modifier
				.align(Alignment.BottomStart)
				.padding(18.dp),
		) {
			IconButton(
				onClick = onRetry,
				modifier = Modifier.size(48.dp),
				shape = CircleShape,
				colors = IconButtonDefaults.iconButtonColors(
					containerColor = Color.White.copy(alpha = 0.2f),
					contentColor = Color.White,
				),
			) {
				Icon(painterResource(R.drawable.ic_retry), stringResource(R.string.cover_retry))
			}
		}
	}
}

/** The size follows the cover and not the text size of the phone, because the letter is a drawing here. */
@Composable
fun JacketLetter(letter: String, size: Dp, color: Color, modifier: Modifier) {
	val fontSize = with(LocalDensity.current) { size.toSp() }
	Text(
		text = letter,
		modifier = modifier
			.wrapContentSize(unbounded = true)
			.clearAndSetSemantics { },
		style = MaterialTheme.typography.headlineMedium.copy(
			fontSize = fontSize,
			// Room for letters that reach below the line
			lineHeight = fontSize * 1.3f,
			fontWeight = FontWeight.Black,
		),
		color = color,
		maxLines = 1,
	)
}

fun String.jacketLetter(): String = firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty()
