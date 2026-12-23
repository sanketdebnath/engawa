package org.koitharu.kotatsu.explore.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.getLocale
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.ui.compose.DeckActionRow
import org.koitharu.kotatsu.core.ui.compose.DeckCaption
import org.koitharu.kotatsu.core.ui.compose.DeckCardShape
import org.koitharu.kotatsu.core.ui.compose.DeckFrame
import org.koitharu.kotatsu.core.ui.compose.DeckThumbnailHeight
import org.koitharu.kotatsu.core.ui.compose.DeckThumbnailWidth
import org.koitharu.kotatsu.core.ui.compose.FlipCard
import org.koitharu.kotatsu.core.ui.compose.glassSource
import org.koitharu.kotatsu.core.ui.compose.hidesMainBar
import org.koitharu.kotatsu.core.util.ext.getDisplayName
import org.koitharu.kotatsu.explore.data.SourceCard
import org.koitharu.kotatsu.library.ui.HeaderListener
import org.koitharu.kotatsu.library.ui.LibraryHeader
import org.koitharu.kotatsu.library.ui.LibraryMenu
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.LoadingMark

interface ExploreListener : HeaderListener, SourceCardListener {

	/** A source that needs a website check offers it from its own error state. */
	fun onOpenSource(card: SourceCard)

	fun onOpenCatalogue()
}

@Composable
fun ExploreScreen(
	items: List<SourceDeckItem>?,
	menu: List<LibraryMenuItem>,
	isGrid: Boolean,
	accountOf: @Composable (SourceCard) -> SourceAccount?,
	scrollToStart: Flow<Unit>,
	listener: ExploreListener,
	isBusy: Boolean = false,
) {
	val sources = items.orEmpty()
	val latestSources by rememberUpdatedState(sources)
	val pagerState = rememberPagerState { latestSources.size }
	val gridState = rememberLazyGridState()
	var isTurned by rememberSaveable { mutableStateOf(false) }
	// Scrolling something that is not laid out suspends for good, and no later request would be heard
	val isLoaded = items != null
	LaunchedEffect(scrollToStart, isGrid, isLoaded) {
		if (isLoaded) {
			scrollToStart.collect {
				if (isGrid) gridState.animateScrollToItem(0) else pagerState.animateScrollToPage(0)
			}
		}
	}
	BackHandler(enabled = isTurned && !isGrid) { isTurned = false }

	val insets = WindowInsets.systemBars.asPaddingValues()
	val direction = LocalLayoutDirection.current
	val sidePadding = PaddingValues(
		start = insets.calculateStartPadding(direction),
		end = insets.calculateEndPadding(direction),
	)
	Surface(
		Modifier
			.fillMaxSize()
			.glassSource(),
		color = MaterialTheme.colorScheme.surface,
	) {
		if (!isGrid) {
			SourceBackdrop(sources.getOrNull(pagerState.currentPage)?.color() ?: Color.Transparent)
		}
		Column(
			Modifier
				.padding(sidePadding)
				.padding(top = insets.calculateTopPadding()),
		) {
			LibraryHeader(stringResource(R.string.explore), menu, isGrid, listener)
			when {
				items == null -> LoadingMark(Modifier.fillMaxSize())
				isGrid -> LazyVerticalGrid(
					columns = GridCells.Adaptive(160.dp),
					modifier = Modifier.hidesMainBar(gridState),
					state = gridState,
					contentPadding = PaddingValues(
						start = 16.dp,
						end = 16.dp,
						top = 4.dp,
						bottom = insets.calculateBottomPadding() + 16.dp,
					),
					horizontalArrangement = Arrangement.spacedBy(10.dp),
					verticalArrangement = Arrangement.spacedBy(10.dp),
				) {
					items(sources, key = { it.key }) { SourceTile(it, listener) }
				}

				else -> DeckFrame(
					items = sources,
					latestItems = { latestSources },
					key = { it.key },
					pagerState = pagerState,
					caption = { SourceCaption(it) },
					actions = { SourceActions(it, isTurned, { isTurned = !isTurned }, listener) },
					thumbnail = { item, isCurrent, onClick -> SourceThumbnail(item, isCurrent, onClick) },
					modifier = Modifier.padding(bottom = insets.calculateBottomPadding()),
				) { item ->
					when (item) {
						is SourceDeckItem.Add -> SourceFront(
							item = item,
							label = item.title(),
							onClick = { if (isCurrent) listener.onOpenCatalogue() else show() },
						)

						is SourceDeckItem.Source -> {
							val isBackShown = isTurned && isSettled
							// Reading the account state asks the site, so only the turned card does it
							val account = if (isBackShown) accountOf(item.card) else null
							FlipCard(
								isTurned = isBackShown,
								front = {
									SourceFront(
										item = item,
										label = stringResource(
											if (isCurrent) R.string.deck_turn_over else R.string.deck_show_title,
											item.title(),
										),
										onClick = { if (isCurrent) isTurned = true else show() },
									)
								},
								back = { SourceCardBack(item.card, account, listener) },
							)
						}
					}
				}
			}
		}
		if (isBusy) {
			LoadingMark(Modifier.fillMaxSize())
		}
	}
}

private fun SourceDeckItem.color(): Color = when (this) {
	is SourceDeckItem.Source -> card.source.cardColor()
	is SourceDeckItem.Add -> AddSourceColor
}

@Composable
private fun SourceDeckItem.title(): String = when (this) {
	is SourceDeckItem.Source -> card.source.getTitle(LocalContext.current)
	is SourceDeckItem.Add -> stringResource(R.string.source_add)
}

@Composable
private fun SourceBackdrop(color: Color) {
	val tint by animateColorAsState(color, label = "sourceBackdrop")
	Box(
		Modifier
			.fillMaxWidth()
			.fillMaxHeight(0.8f)
			.background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.5f), Color.Transparent))),
	)
}

@Composable
private fun SourceFront(item: SourceDeckItem, label: String, onClick: () -> Unit) {
	Box(
		Modifier
			.fillMaxSize()
			.clip(DeckCardShape)
			.background(item.color())
			.clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
	) {
		when (item) {
			is SourceDeckItem.Add -> Icon(
				painter = painterResource(R.drawable.ic_add),
				contentDescription = null,
				modifier = Modifier
					.align(Alignment.Center)
					.size(96.dp),
				tint = Color.White,
			)

			is SourceDeckItem.Source -> if (item.card.covers.isEmpty()) {
				SourceMark(
					source = item.card.source,
					size = 128.dp,
					modifier = Modifier.align(Alignment.Center),
					background = Color.White.copy(alpha = 0.14f),
				)
			} else {
				FannedCovers(
					source = item.card.source,
					covers = item.card.covers,
					coverWidth = 142.dp,
					modifier = Modifier
						.fillMaxWidth()
						.padding(top = 40.dp),
				)
			}
		}
		Row(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.padding(20.dp),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (item is SourceDeckItem.Source && item.card.covers.isNotEmpty()) {
				SourceMark(
					source = item.card.source,
					size = 52.dp,
					background = Color.White.copy(alpha = 0.94f),
					textColor = item.color(),
				)
			}
			Text(
				text = when (item) {
					is SourceDeckItem.Add -> stringResource(R.string.source_available, item.availableCount)
					is SourceDeckItem.Source -> when {
						item.card.needsCheck -> stringResource(R.string.source_needs_check)
						item.card.source.isPinned -> stringResource(R.string.source_kept_front)
						item.card.libraryCount > 0 -> libraryText(item.card)
						item.card.lastUsedAt == 0L -> stringResource(R.string.source_not_opened)
						else -> ""
					}
				},
				style = MaterialTheme.typography.labelLarge,
				color = Color.White,
			)
		}
	}
}

@Composable
private fun SourceCaption(item: SourceDeckItem) {
	DeckCaption(
		title = item.title(),
		support = when (item) {
			is SourceDeckItem.Add -> stringResource(R.string.source_add_hint)
			is SourceDeckItem.Source -> when {
				item.card.needsCheck -> stringResource(R.string.source_check_hint)
				item.card.lastUsedAt > 0L -> stringResource(
					R.string.source_caption_used,
					item.card.source.getLocale().getDisplayName(LocalContext.current),
					lastUsedText(item.card),
				)

				else -> item.card.source.getLocale().getDisplayName(LocalContext.current)
			}
		},
	)
}

@Composable
private fun SourceActions(
	item: SourceDeckItem,
	isTurned: Boolean,
	onTurn: () -> Unit,
	listener: ExploreListener,
) {
	when (item) {
		is SourceDeckItem.Add -> DeckActionRow(
			label = stringResource(R.string.source_open_catalogue),
			onClick = listener::onOpenCatalogue,
		)

		is SourceDeckItem.Source -> DeckActionRow(
			label = stringResource(R.string.source_browse, item.title()),
			onClick = { listener.onOpenSource(item.card) },
			turnIcon = if (isTurned) R.drawable.ic_images else R.drawable.ic_info_outline,
			turnLabel = stringResource(if (isTurned) R.string.source_show_front else R.string.source_about),
			onTurn = onTurn,
		)
	}
}

@Composable
private fun SourceThumbnail(item: SourceDeckItem, isCurrent: Boolean, onClick: () -> Unit) {
	val title = item.title()
	val size = if (isCurrent) 40.dp else 32.dp
	Box(
		modifier = Modifier
			.size(DeckThumbnailWidth, DeckThumbnailHeight)
			.clickable(role = Role.Button, onClick = onClick)
			.semantics {
				contentDescription = title
				selected = isCurrent
			}
			.alpha(if (isCurrent) 1f else 0.7f),
		contentAlignment = Alignment.Center,
	) {
		when (item) {
			is SourceDeckItem.Source -> SourceMark(item.card.source, size)
			is SourceDeckItem.Add -> Icon(
				painter = painterResource(R.drawable.ic_add),
				contentDescription = null,
				modifier = Modifier
					.size(size)
					.clip(MaterialTheme.shapes.medium)
					.background(AddSourceColor)
					.padding(6.dp),
				tint = Color.White,
			)
		}
	}
}

@Composable
private fun sourceMenu(card: SourceCard, listener: ExploreListener): List<LibraryMenuItem> {
	val isPinned = card.source.isPinned
	return listOfNotNull(
		LibraryMenuItem(
			title = stringResource(if (isPinned) R.string.source_unpin else R.string.source_pin),
			icon = if (isPinned) R.drawable.ic_unpin else R.drawable.ic_pin,
		) { listener.onPinClick(card) },
		LibraryMenuItem(stringResource(R.string.source_random), R.drawable.ic_dice) { listener.onRandomClick(card) },
		LibraryMenuItem(stringResource(R.string.create_shortcut), R.drawable.ic_shortcut) {
			listener.onShortcutClick(card)
		},
		LibraryMenuItem(stringResource(R.string.settings), R.drawable.ic_settings) {
			listener.onMoreSettingsClick(card)
		},
		if (card.canRemove) {
			LibraryMenuItem(stringResource(R.string.source_remove), R.drawable.ic_delete) { listener.onRemoveClick(card) }
		} else {
			null
		},
	)
}

@Composable
private fun SourceTile(item: SourceDeckItem, listener: ExploreListener) {
	var isMenuOpen by remember { mutableStateOf(false) }
	val shape = RoundedCornerShape(32.dp)
	Surface(
		modifier = Modifier
			.height(204.dp)
			.clip(shape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = if (item is SourceDeckItem.Source) stringResource(R.string.options) else null,
				// The tile has no back to turn to, so its actions are in a menu
				onLongClick = if (item is SourceDeckItem.Source) {
					{ isMenuOpen = true }
				} else {
					null
				},
				onClick = {
					when (item) {
						is SourceDeckItem.Source -> listener.onOpenSource(item.card)
						is SourceDeckItem.Add -> listener.onOpenCatalogue()
					}
				},
			),
		shape = shape,
		color = item.color(),
		contentColor = Color.White,
	) {
		if (item is SourceDeckItem.Source) {
			LibraryMenu(sourceMenu(item.card, listener), isMenuOpen) { isMenuOpen = false }
		}
		Box {
			when (item) {
				is SourceDeckItem.Source -> if (item.card.covers.isEmpty()) {
					SourceMark(
						source = item.card.source,
						size = 72.dp,
						modifier = Modifier
							.align(Alignment.TopCenter)
							.padding(top = 32.dp),
						background = Color.White.copy(alpha = 0.14f),
					)
				} else {
					FannedCovers(
						source = item.card.source,
						covers = item.card.covers,
						coverWidth = 74.dp,
						modifier = Modifier
							.fillMaxWidth()
							.padding(top = 16.dp),
					)
				}

				is SourceDeckItem.Add -> Icon(
					painter = painterResource(R.drawable.ic_add),
					contentDescription = null,
					modifier = Modifier
						.align(Alignment.TopCenter)
						.padding(top = 40.dp)
						.size(56.dp),
				)
			}
			if (item is SourceDeckItem.Source && item.card.source.isPinned) {
				Icon(
					painter = painterResource(R.drawable.ic_pin),
					contentDescription = stringResource(R.string.source_kept_front),
					modifier = Modifier
						.align(Alignment.TopEnd)
						.padding(14.dp)
						.size(20.dp),
				)
			}
			Column(
				Modifier
					.align(Alignment.BottomStart)
					.padding(start = 16.dp, end = 12.dp, bottom = 13.dp),
			) {
				Text(
					text = item.title(),
					style = MaterialTheme.typography.titleSmall,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					text = when (item) {
						is SourceDeckItem.Add -> stringResource(R.string.source_available, item.availableCount)
						is SourceDeckItem.Source -> if (item.card.needsCheck) {
							stringResource(R.string.source_needs_check)
						} else {
							item.card.source.getLocale().getDisplayName(LocalContext.current)
						}
					},
					style = MaterialTheme.typography.bodySmall,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}
