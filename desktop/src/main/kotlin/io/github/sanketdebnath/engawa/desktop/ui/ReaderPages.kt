package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.maxBitmapSize
import coil3.size.Size
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.error_details
import io.github.sanketdebnath.engawa.desktop.resources.page_failed
import io.github.sanketdebnath.engawa.desktop.resources.page_label
import io.github.sanketdebnath.engawa.desktop.resources.page_loading
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import kotlinx.coroutines.flow.mapNotNull
import okio.IOException
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaPage

/** One turn of the wheel sends several events, and each would turn a page. */
private const val WHEEL_PAUSE_MS = 180L

/** The shape of a page before it has arrived. */
private const val USUAL_RATIO = 1.46f

private val StripWidth = 640.dp

/** One page, or two that lie side by side. */
@Composable
fun Spread(reader: ReaderState, sources: Sources, modifier: Modifier = Modifier) {
	val shown = reader.shown
	var moved by remember(reader.chapterIndex, shown.first, reader.zoom == 1f) { mutableStateOf(Offset.Zero) }
	var lastTurn by remember { mutableLongStateOf(0L) }
	Row(
		modifier
			.fillMaxSize()
			.clipToBounds()
			.onPointerEvent(PointerEventType.Scroll) { event ->
				val change = event.changes.first()
				val delta = change.scrollDelta.x + change.scrollDelta.y
				if (change.isConsumed || delta == 0f) {
					return@onPointerEvent
				}
				if (reader.zoom > 1f) {
					moved -= change.scrollDelta * (size.height / 10f)
				} else if (change.uptimeMillis - lastTurn > WHEEL_PAUSE_MS) {
					lastTurn = change.uptimeMillis
					if (delta > 0) reader.next() else reader.previous()
				}
			}
			.pointerInput(reader) {
				detectDragGestures { change, amount ->
					if (reader.zoom > 1f) {
						change.consume()
						moved += amount
					}
				}
			}
			.graphicsLayer {
				val zoom = reader.zoom
				val roomX = size.width * (zoom - 1f) / 2
				val roomY = size.height * (zoom - 1f) / 2
				scaleX = zoom
				scaleY = zoom
				translationX = moved.x.coerceIn(-roomX, roomX)
				translationY = moved.y.coerceIn(-roomY, roomY)
			},
	) {
		val isPair = shown.first != shown.last
		val order = if (reader.isRightToLeft) shown.reversed() else shown.toList()
		order.forEachIndexed { place, index ->
			key(index) {
				Page(
					reader, index, sources,
					modifier = Modifier.weight(1f).fillMaxHeight(),
					// Two pages meet in the middle, as in a book
					alignment = when {
						!isPair -> Alignment.Center
						place == 0 -> Alignment.CenterEnd
						else -> Alignment.CenterStart
					},
					contentScale = ContentScale.Fit,
				)
			}
		}
	}
}

/** All pages below each other, with the end of the chapter as the last one. */
@Composable
fun PageStrip(reader: ReaderState, sources: Sources, modifier: Modifier = Modifier, end: @Composable (Modifier) -> Unit) {
	val pages = reader.pages.orEmpty()
	val list = rememberLazyListState(reader.page)
	LaunchedEffect(list) {
		snapshotFlow { list.layoutInfo }
			.mapNotNull { layout ->
				val middle = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
				layout.visibleItemsInfo.lastOrNull { it.offset <= middle }?.index
			}
			.collect(reader::onScrolledTo)
	}
	LaunchedEffect(list) {
		reader.scrolls.collect { list.animateScrollBy(it * list.layoutInfo.viewportSize.height) }
	}
	LaunchedEffect(list) { reader.jumps.collect { list.scrollToItem(it) } }
	BoxWithConstraints(modifier.fillMaxSize()) {
		val width = min(StripWidth * reader.zoom, maxWidth)
		LazyColumn(Modifier.fillMaxSize(), list, horizontalAlignment = Alignment.CenterHorizontally) {
			itemsIndexed(pages, key = { index, _ -> index }) { index, _ ->
				Page(
					reader, index, sources,
					modifier = Modifier.width(width).height(width * (reader.shapeOf(index) ?: USUAL_RATIO)),
					alignment = Alignment.Center,
					contentScale = ContentScale.FillBounds,
				)
			}
			item { end(Modifier.fillParentMaxSize()) }
		}
	}
}

@Composable
private fun Page(
	reader: ReaderState,
	index: Int,
	sources: Sources,
	modifier: Modifier,
	alignment: Alignment,
	contentScale: ContentScale,
) {
	val page = reader.pages?.getOrNull(index) ?: return
	var attempt by remember(page) { mutableIntStateOf(0) }
	var request by remember(page, attempt) { mutableStateOf<ImageRequest?>(null) }
	var isLoaded by remember(page, attempt) { mutableStateOf(false) }
	var failure by remember(page, attempt) { mutableStateOf<Throwable?>(null) }
	LaunchedEffect(page, attempt) {
		try {
			request = pageRequest(sources.pageUrl(page), page)
		} catch (e: IOException) {
			failure = e
		}
	}
	Box(modifier, contentAlignment = Alignment.Center) {
		if (failure == null) {
			request?.let {
				AsyncImage(
					model = it,
					contentDescription = stringResource(Res.string.page_label, index + 1),
					imageLoader = LocalCoverLoader.current,
					modifier = Modifier.fillMaxSize(),
					onSuccess = { state ->
						isLoaded = true
						val image = state.result.image
						reader.onShapeKnown(index, image.height.toFloat() / image.width)
					},
					onError = { state -> failure = state.result.throwable },
					alignment = alignment,
					contentScale = contentScale,
					// A page is mostly drawn smaller than it is, where the default leaves jagged lines
					filterQuality = FilterQuality.Medium,
				)
			}
		}
		if (!isLoaded) {
			Box(
				Modifier
					.align(alignment)
					.aspectRatio(1 / USUAL_RATIO, matchHeightConstraintsFirst = true)
					.background(MaterialTheme.colorScheme.surfaceContainerLow),
				contentAlignment = Alignment.Center,
			) {
				val error = failure
				if (error != null) {
					PageProblem(stringResource(Res.string.page_failed, index + 1), error) { attempt++ }
				} else {
					PageProgress(stringResource(Res.string.page_loading, index + 1))
				}
			}
		}
	}
}

/** Pages keep their full size, because text on them has to stay sharp. */
fun pageRequest(url: String, page: MangaPage): ImageRequest = imageRequest(url, page.source).newBuilder()
	.size(Size.ORIGINAL)
	.maxBitmapSize(Size.ORIGINAL)
	.build()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PageProgress(text: String) = Column(
	horizontalAlignment = Alignment.CenterHorizontally,
	verticalArrangement = Arrangement.spacedBy(16.dp),
) {
	LinearWavyProgressIndicator(
		Modifier.width(176.dp),
		color = MaterialTheme.colorScheme.onSurface,
		trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
	)
	Text(text, style = MaterialTheme.typography.labelLarge)
}

@Composable
fun PageProblem(title: String, error: Throwable, onRetry: () -> Unit) = Column(
	Modifier.padding(24.dp).widthIn(max = 360.dp),
	verticalArrangement = Arrangement.spacedBy(12.dp),
) {
	Text(title, style = MaterialTheme.typography.headlineMedium)
	Text(
		failureText(error),
		color = MaterialTheme.colorScheme.onSurfaceVariant,
		style = MaterialTheme.typography.bodyLarge,
	)
	var hasDetails by remember { mutableStateOf(false) }
	Row(
		Modifier.padding(top = 12.dp),
		horizontalArrangement = Arrangement.spacedBy(4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		PrimaryButton(stringResource(Res.string.try_again), onRetry, Modifier.weight(1f).height(56.dp))
		TonalButton(
			stringResource(Res.string.error_details),
			icon = null,
			onClick = { hasDetails = true },
			modifier = Modifier.height(56.dp),
		)
	}
	if (hasDetails) ErrorDetails(title, error) { hasDetails = false }
}
