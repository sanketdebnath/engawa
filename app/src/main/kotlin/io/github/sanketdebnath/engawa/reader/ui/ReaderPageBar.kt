package io.github.sanketdebnath.engawa.reader.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.ReaderControl
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.library.ui.InkSlider
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderUiState
import kotlin.math.roundToInt

private const val MAX_NEIGHBOURS = 3
private const val NEIGHBOUR_ALPHA = 0.6f
private val SlotWidth = 48.dp

/**
 * Where the reader is in the chapter, and the ways to jump.
 *
 * @param pages the pages of the open chapter
 * @param thumbnails null where small pictures of the pages do not help
 * @param isSlim everything in one row, for a screen on its side where the page needs the height
 */
@Composable
fun ReaderPageBar(
	uiState: ReaderUiState?,
	pages: List<ReaderPage>,
	controls: Set<ReaderControl>,
	isReversed: Boolean,
	thumbnails: PageThumbnails?,
	listener: ReaderChromeListener,
	modifier: Modifier = Modifier,
	isSlim: Boolean = false,
) {
	val currentPage = uiState?.currentPage ?: 0
	var draggedPage by remember(uiState?.chapter?.id, currentPage) { mutableStateOf<Int?>(null) }
	val position = when {
		uiState == null || uiState.totalPages <= 0 -> stringResource(R.string.loading_)
		draggedPage == null && uiState.secondPage > currentPage -> stringResource(
			R.string.reader_pages_position,
			currentPage + 1,
			uiState.secondPage + 1,
			uiState.totalPages,
		)

		else -> stringResource(R.string.reader_page_position, (draggedPage ?: currentPage) + 1, uiState.totalPages)
	}
	val isJumpAvailable = uiState?.isSliderAvailable() == true
	val hasSlider = ReaderControl.SLIDER in controls
	GlassSurface(RoundedCornerShape(34.dp), modifier) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 8.dp, vertical = if (isSlim) 0.dp else 10.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			if (thumbnails != null && uiState != null && isJumpAvailable) {
				InReadingDirection(isReversed) {
					ThumbnailStrip(uiState, pages, thumbnails, listener::switchPageTo)
				}
			}
			if (hasSlider && !isSlim) {
				PagePosition(position)
			}
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(min = 24.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				if (ReaderControl.PREV_CHAPTER in controls) {
					ReaderButton(
						icon = R.drawable.ic_prev,
						label = stringResource(R.string.prev_chapter),
						onClick = { listener.switchChapterBy(-1) },
						isEnabled = uiState?.hasPreviousChapter() == true,
					)
				}
				if (hasSlider && isSlim) {
					PagePosition(position, Modifier.padding(horizontal = 8.dp))
				}
				Box(
					modifier = Modifier
						.weight(1f)
						.padding(horizontal = 8.dp),
					contentAlignment = Alignment.Center,
				) {
					if (hasSlider) {
						val lastPage = ((uiState?.totalPages ?: 0) - 1).coerceAtLeast(1)
						InReadingDirection(isReversed) {
							InkSlider(
								value = (draggedPage ?: currentPage).coerceIn(0, lastPage).toFloat(),
								range = 0f..lastPage.toFloat(),
								label = stringResource(R.string.pages),
								valueText = position,
								onChange = { draggedPage = it.roundToInt() },
								isEnabled = isJumpAvailable,
								isValueShown = false,
								steps = lastPage - 1,
								onChangeFinished = {
									val target = draggedPage
									if (target == currentPage) {
										draggedPage = null
									} else if (target != null) {
										listener.switchPageTo(target)
									}
								},
							)
						}
					} else {
						PagePosition(position)
					}
				}
				if (ReaderControl.NEXT_CHAPTER in controls) {
					ReaderButton(
						icon = R.drawable.ic_next,
						label = stringResource(R.string.next_chapter),
						onClick = { listener.switchChapterBy(1) },
						isEnabled = uiState?.hasNextChapter() == true,
					)
				}
			}
		}
	}
}

@Composable
private fun PagePosition(text: String, modifier: Modifier = Modifier) {
	Text(
		text = text,
		modifier = modifier,
		style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
		textAlign = TextAlign.Center,
	)
}

/** Lays pages out the way they are read, whatever the direction of the app language. */
@Composable
private fun InReadingDirection(isReversed: Boolean, content: @Composable () -> Unit) {
	val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
	val direction = if (isReversed != isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
	CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
}

/** The current page stays in the middle, and only its neighbours are loaded. */
@Composable
private fun ThumbnailStrip(
	uiState: ReaderUiState,
	pages: List<ReaderPage>,
	thumbnails: PageThumbnails,
	onPageClick: (Int) -> Unit,
) {
	BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
		val neighbours = neighbourCount(slots = (maxWidth / SlotWidth).toInt())
		Row(Modifier.height(70.dp), verticalAlignment = Alignment.CenterVertically) {
			for (index in uiState.currentPage - neighbours..uiState.currentPage + neighbours) {
				val page = pages.getOrNull(index)
				key(page ?: index) {
					if (index in 0 until uiState.totalPages) {
						Thumbnail(
							page = page,
							index = index,
							isCurrent = index == uiState.currentPage,
							thumbnails = thumbnails,
							onClick = { onPageClick(index) },
						)
					} else {
						Spacer(Modifier.width(SlotWidth))
					}
				}
			}
		}
	}
}

/** How many pages fit on each side of the current one. */
internal fun neighbourCount(slots: Int): Int = ((slots - 1) / 2).coerceIn(0, MAX_NEIGHBOURS)

@Composable
private fun Thumbnail(
	page: ReaderPage?,
	index: Int,
	isCurrent: Boolean,
	thumbnails: PageThumbnails,
	onClick: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val context = LocalContext.current
	val shape = RoundedCornerShape(9.dp)
	val description = stringResource(R.string.deck_page, index + 1)
	var isLoaded by remember(page) { mutableStateOf(false) }
	val picture by produceState<Uri?>(null, page) {
		value = page?.let { thumbnails.find(it.toMangaPage()) }
	}
	Box(
		modifier = Modifier
			.width(SlotWidth)
			.height(70.dp)
			.clickable(onClick = onClick)
			.semantics {
				contentDescription = description
				selected = isCurrent
			},
		contentAlignment = Alignment.Center,
	) {
		Box(
			modifier = Modifier
				.then(if (isCurrent) Modifier.size(48.dp, 70.dp) else Modifier.size(40.dp, 58.dp))
				.clip(shape)
				.background(colors.secondaryContainer)
				.then(if (isCurrent) Modifier.border(3.dp, colors.onSurface, shape) else Modifier),
			contentAlignment = Alignment.Center,
		) {
			// Stays when there is no picture, or none is allowed on this network
			if (!isLoaded) {
				Text(
					text = (index + 1).toString(),
					modifier = Modifier.clearAndSetSemantics { },
					style = MaterialTheme.typography.labelMedium,
					color = colors.onSecondaryContainer,
					maxLines = 1,
				)
			}
			if (page != null && picture != null) {
				val request = remember(picture) {
					ImageRequest.Builder(context)
						.data(picture)
						.mangaSourceExtra(page.source)
						.crossfade(true)
						.build()
				}
				AsyncImage(
					model = request,
					contentDescription = null,
					imageLoader = LocalCoverLoader.current,
					modifier = Modifier
						.fillMaxSize()
						.then(if (isCurrent) Modifier.padding(3.dp) else Modifier),
					onSuccess = { isLoaded = true },
					contentScale = ContentScale.Crop,
					alpha = if (isCurrent) 1f else NEIGHBOUR_ALPHA,
				)
			}
		}
	}
}
