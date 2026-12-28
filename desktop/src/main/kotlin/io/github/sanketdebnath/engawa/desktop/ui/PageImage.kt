package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.page_label
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaPage
import java.io.IOException

private val TileCorner = 22.dp

/** A page to choose, with its [number] in one corner. */
@Composable
fun PageTile(
	page: MangaPage,
	number: Int,
	isCurrent: Boolean,
	sources: Sources,
	onClick: () -> Unit,
	modifier: Modifier,
	numberPlace: Alignment,
) {
	val colors = MaterialTheme.colorScheme
	Box(
		modifier
			.then(if (isCurrent) Modifier.chosenRing(colors.onSurface, TileCorner) else Modifier)
			.clip(RoundedCornerShape(TileCorner))
			.clickable(role = Role.Button, onClick = onClick)
			.semantics(mergeDescendants = true) { selected = isCurrent },
	) {
		PageImage(page, number, sources, Modifier.fillMaxSize())
		Text(
			number.toString(),
			Modifier
				.align(numberPlace)
				.padding(8.dp)
				.background(colors.onSurface, CircleShape)
				.padding(horizontal = 9.dp, vertical = 3.dp),
			color = colors.surface,
			style = MaterialTheme.typography.labelSmall,
		)
	}
}

/**
 * A small picture of a page. Its ground stays empty when it cannot be loaded, as its number still says which one it is.
 *
 * @param number counted from 1
 */
@Composable
fun PageImage(page: MangaPage, number: Int, sources: Sources, modifier: Modifier = Modifier) {
	val request by produceState<ImageRequest?>(null, page.id, sources) {
		value = try {
			imageRequest(sources.pageUrl(page), page.source)
		} catch (_: IOException) {
			null
		}
	}
	Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
		request?.let {
			AsyncImage(
				model = it,
				contentDescription = stringResource(Res.string.page_label, number),
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier.fillMaxSize(),
				alignment = Alignment.TopCenter,
				contentScale = ContentScale.Crop,
			)
		}
	}
}
