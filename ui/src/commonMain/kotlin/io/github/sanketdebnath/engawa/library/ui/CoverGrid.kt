package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.errorText
import io.github.sanketdebnath.engawa.core.ui.compose.fadeBehindButtons
import io.github.sanketdebnath.engawa.core.ui.compose.keepWordsWhole
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.ui.model.ButtonFooter
import io.github.sanketdebnath.engawa.list.ui.model.ErrorFooter
import io.github.sanketdebnath.engawa.list.ui.model.InfoModel
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingFooter
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaDetailedListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaGridModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.list.ui.model.TipModel
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.browse_search_everywhere
import io.github.sanketdebnath.engawa.ui.resources.deck_in_favourites
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.deck_select
import io.github.sanketdebnath.engawa.ui.resources.ic_alert_outline
import io.github.sanketdebnath.engawa.ui.resources.ic_check
import io.github.sanketdebnath.engawa.ui.resources.ic_close
import io.github.sanketdebnath.engawa.ui.resources.ic_heart
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.remove
import io.github.sanketdebnath.engawa.ui.resources.try_again
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val MinCellWidth = 104.dp

@Composable
fun CoverGrid(
	rows: List<ListModel>,
	gridState: LazyGridState,
	gridScale: Float,
	selectedIds: Set<Long>,
	contentPadding: PaddingValues,
	onClick: (MangaListModel) -> Unit,
	onLongClick: (MangaListModel) -> Unit,
	header: @Composable () -> Unit,
	modifier: Modifier = Modifier,
	footer: ListModel? = null,
	onFooterClick: () -> Unit = {},
	// Only a catalogue needs it: in the reader's own lists a heart on most covers says nothing
	marksFavourites: Boolean = false,
) {
	val hasGridCells = rows.any { it is MangaGridModel }
	LazyVerticalGrid(
		columns = GridCells.Adaptive(MinCellWidth * gridScale),
		modifier = modifier.fadeBehindButtons(),
		state = gridState,
		contentPadding = contentPadding,
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalArrangement = Arrangement.spacedBy(if (hasGridCells) 18.dp else 6.dp),
	) {
		item(key = "header", span = { GridItemSpan(maxLineSpan) }) { header() }
		itemsIndexed(
			items = rows,
			// The same header can come up twice, so headers are keyed by place
			key = { index, row -> if (row is MangaListModel) row.id else "header$index" },
			span = { _, row -> if (row is MangaGridModel) GridItemSpan(1) else GridItemSpan(maxLineSpan) },
			contentType = { _, row -> row::class },
		) { _, row ->
			when (row) {
				// The list view models choose the model by the look that is set in the list options
				is MangaListModel -> when (row) {
					is MangaGridModel -> GridCover(
						item = row,
						isSelected = row.id in selectedIds,
						isMarkedFavourite = marksFavourites && row.isFavorite,
						onClick = { onClick(row) },
						onLongClick = { onLongClick(row) },
					)

					is MangaCompactListModel -> CompactCoverRow(
						item = row,
						isSelected = row.id in selectedIds,
						onClick = { onClick(row) },
						onLongClick = { onLongClick(row) },
					)

					is MangaDetailedListModel -> DetailedCoverRow(
						item = row,
						isSelected = row.id in selectedIds,
						onClick = { onClick(row) },
						onLongClick = { onLongClick(row) },
					)
				}

				is ListHeader -> Text(
					text = row.text(),
					modifier = Modifier
						.padding(horizontal = 4.dp)
						.semantics { heading() },
					style = MaterialTheme.typography.titleSmall,
				)
			}
		}
		when (footer) {
			is LoadingFooter -> item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
				LoadingMark(Modifier.padding(vertical = 12.dp))
			}

			is ButtonFooter -> item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
				TonalButton(stringResource(footer.text), onFooterClick, icon = painterResource(Res.drawable.ic_search))
			}
		}
	}
}

@Composable
private fun GridCover(
	item: MangaListModel,
	isSelected: Boolean,
	isMarkedFavourite: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val corner by animateDpAsState(if (isSelected) 34.dp else 22.dp, label = "coverCorner")
	val shape = RoundedCornerShape(corner)
	Column(
		modifier = Modifier
			.clip(RoundedCornerShape(topStart = corner, topEnd = corner))
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(Res.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics { selected = isSelected },
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Box {
			Cover(
				item = item,
				modifier = Modifier
					.fillMaxWidth()
					.aspectRatio(30f / 43f)
					.clip(shape)
					.then(if (isSelected) Modifier.border(4.dp, colors.onSurface, shape) else Modifier),
			)
			when {
				isSelected -> Badge {
					Icon(painterResource(Res.drawable.ic_check), contentDescription = null, Modifier.size(20.dp))
				}

				item.counter > 0 -> Badge {
					Text(
						text = item.counter.toString(),
						modifier = Modifier.padding(horizontal = 8.dp),
						style = MaterialTheme.typography.labelMedium,
					)
				}

				isMarkedFavourite -> Badge {
					Icon(
						painter = painterResource(Res.drawable.ic_heart),
						contentDescription = stringResource(Res.string.deck_in_favourites),
						modifier = Modifier.size(20.dp),
					)
				}
			}
		}
		CoverTitle(item.title)
	}
}

@Composable
fun CoverTitle(title: String) = Text(
	text = title,
	autoSize = keepWordsWhole(MaterialTheme.typography.labelMedium),
	style = MaterialTheme.typography.labelMedium,
	maxLines = 2,
	overflow = TextOverflow.Ellipsis,
)

@Composable
private fun BoxScope.Badge(content: @Composable () -> Unit) {
	Surface(
		modifier = Modifier
			.align(Alignment.TopEnd)
			.padding(8.dp),
		shape = CircleShape,
		color = MaterialTheme.colorScheme.onSurface,
		contentColor = MaterialTheme.colorScheme.surface,
	) {
		Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
			Box(Modifier.padding(horizontal = 5.dp)) { content() }
		}
	}
}

@Composable
fun FilterChips(
	filters: List<ChipsView.ChipModel>,
	onClick: (ListFilterOption) -> Unit,
	modifier: Modifier = Modifier,
	contentPadding: PaddingValues = PaddingValues(0.dp),
) = ChipRow(filters, { chip -> (chip.data as? ListFilterOption)?.let(onClick) }, modifier, contentPadding)

@Composable
fun ChipRow(
	chips: List<ChipsView.ChipModel>,
	onClick: (ChipsView.ChipModel) -> Unit,
	modifier: Modifier = Modifier,
	contentPadding: PaddingValues = PaddingValues(0.dp),
	state: LazyListState = rememberLazyListState(),
	height: Dp = 48.dp,
) {
	val colors = MaterialTheme.colorScheme
	LazyRow(modifier, state, contentPadding, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
		items(chips) { chip ->
			PressableSurface(
				onClick = { onClick(chip) },
				corners = Corners(if (chip.isChecked) height / 2 else 16.dp),
				color = if (chip.isChecked) colors.onSurface else colors.surfaceContainerHigh,
				contentColor = if (chip.isChecked) colors.surface else colors.onSurface,
				modifier = Modifier
					.height(height)
					.semantics { selected = chip.isChecked },
			) {
				Row(
					modifier = Modifier.padding(horizontal = if (height < 48.dp) 16.dp else 18.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Text(
						text = chip.title ?: chip.titleRes?.let { stringResource(it) }.orEmpty(),
						style = MaterialTheme.typography.labelLarge,
					)
					if (chip.isCloseable) {
						Icon(
							painter = painterResource(Res.drawable.ic_close),
							contentDescription = stringResource(Res.string.remove),
							modifier = Modifier.size(20.dp),
						)
					}
				}
			}
		}
	}
}

/** One-line messages that belong to the whole list, such as incognito mode or missing storage access. */
@Composable
fun Notice(notice: ListModel, listener: LibraryListener, modifier: Modifier = Modifier) {
	val title: String
	val text: String
	val icon: DrawableResource
	when (notice) {
		is InfoModel -> {
			title = stringResource(notice.title)
			text = stringResource(notice.text)
			icon = notice.icon
		}

		is TipModel -> {
			title = stringResource(notice.title)
			text = stringResource(notice.text)
			icon = notice.icon
		}

		is ErrorFooter -> {
			title = stringResource(Res.string.deck_load_failed)
			text = errorText(notice.exception)
			icon = Res.drawable.ic_alert_outline
		}

		else -> return
	}
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(26.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
				Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp))
				Column(Modifier.weight(1f)) {
					Text(title, style = MaterialTheme.typography.labelLarge)
					Text(
						text = text,
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
			when (notice) {
				is TipModel -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
					NoticeButton(notice.primaryButtonText, 0, 2, listener::onNoticePrimaryClick)
					NoticeButton(notice.secondaryButtonText, 1, 2, listener::onNoticeSecondaryClick)
				}

				is ErrorFooter -> NoticeButton(Res.string.try_again, 0, 1) { listener.onRetryClick(notice.exception) }
			}
		}
	}
}

@Composable
private fun NoticeButton(title: StringResource, index: Int, count: Int, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners.row(index, count, 24.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		modifier = Modifier.height(48.dp),
	) {
		Box(Modifier.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
			Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
		}
	}
}
