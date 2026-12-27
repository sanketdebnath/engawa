package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.copy_link
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

const val COVER_RATIO = 330f / 473f

/** How much of a cover shows through the ground. */
private const val BACKDROP_ALPHA = 0.42f

/** A white cover would turn the dark ground so grey that text on it falls below a contrast of 4.5. */
private val DimWhite by lazy { ColorFilter.tint(Color(0xFFCCCCCC), BlendMode.Modulate) }

/** The cover, or the title while there is no picture to show. */
@Composable
fun Cover(manga: Manga, modifier: Modifier = Modifier, hasTitle: Boolean = true) {
	var isLoaded by remember(manga.coverUrl) { mutableStateOf(false) }
	Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
		if (!isLoaded && hasTitle) {
			Text(
				manga.title,
				modifier = Modifier.padding(16.dp),
				style = MaterialTheme.typography.titleSmall,
				textAlign = TextAlign.Center,
				overflow = TextOverflow.Ellipsis,
			)
		}
		AsyncImage(
			model = remember(manga.coverUrl) { imageRequest(manga.coverUrl, manga.source) },
			contentDescription = null,
			imageLoader = LocalCoverLoader.current,
			modifier = Modifier.fillMaxSize(),
			onSuccess = { isLoaded = true },
			contentScale = ContentScale.Crop,
		)
	}
}

/** The current cover, blurred behind the Deck. It fades out before it reaches the rail and the pane. */
@Composable
fun Backdrop(manga: Manga, modifier: Modifier = Modifier) {
	val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
	Box(
		modifier
			.fillMaxSize()
			.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
			.fadeSides(start = 0.14f, end = 0.82f),
	) {
		AsyncImage(
			model = remember(manga.coverUrl) { imageRequest(manga.coverUrl, manga.source) },
			contentDescription = null,
			imageLoader = LocalCoverLoader.current,
			modifier = Modifier.fillMaxSize().scale(1.2f).blur(60.dp),
			alpha = BACKDROP_ALPHA,
			colorFilter = if (isDark) DimWhite else null,
			contentScale = ContentScale.Crop,
		)
	}
}

/** Needs a layer of its own, or it would erase what lies behind as well. */
fun Modifier.fadeSides(start: Float, end: Float): Modifier = drawWithContent {
	drawContent()
	drawRect(
		brush = Brush.horizontalGradient(
			0f to Color.Transparent,
			start to Color.Black,
			end to Color.Black,
			1f to Color.Transparent,
		),
		blendMode = BlendMode.DstIn,
	)
}

/** What a right-click on a manga offers. */
@Composable
fun MangaMenu(manga: Manga, content: @Composable () -> Unit) {
	val openLabel = stringResource(Res.string.open_website)
	val copyLabel = stringResource(Res.string.copy_link)
	val address = webAddress(manga.publicUrl)
	ContextMenuArea(
		items = {
			if (address == null) {
				emptyList()
			} else {
				listOf(
					ContextMenuItem(openLabel) { openWebsite(address) },
					ContextMenuItem(copyLabel) {
						Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(address.toString()), null)
					},
				)
			}
		},
		content = content,
	)
}
