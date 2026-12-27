package io.github.sanketdebnath.engawa.download.ui.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen

private val SelectionBarHeight = 64.dp

internal interface DownloadsListener : DownloadActions {

	fun onBack()

	fun onSettings()

	fun onPauseAll()

	fun onResumeAll()

	fun onCancelAll()

	fun onRemoveCompleted()

	fun onPauseSelected(ids: Set<Long>)

	fun onResumeSelected(ids: Set<Long>)

	fun onCancelSelected(ids: Set<Long>)

	fun onRemoveSelected(ids: Set<Long>)
}

private enum class Confirmation { CANCEL_ALL, REMOVE_COMPLETED }

@Composable
internal fun DownloadsScreen(
	items: List<ListModel>,
	hasActiveWorks: Boolean,
	hasPausedWorks: Boolean,
	hasCancellableWorks: Boolean,
	listener: DownloadsListener,
) {
	val downloads = remember(items) { items.filterIsInstance<DownloadItemModel>() }
	var selection by rememberSaveable { mutableStateOf(emptyList<Long>()) }
	val selected = remember(downloads, selection) { downloads.filter { it.selectionId in selection } }
	val isSelecting = selected.isNotEmpty()
	var confirmation by rememberSaveable { mutableStateOf<Confirmation?>(null) }
	var isMenuOpen by remember { mutableStateOf(false) }
	BackHandler(enabled = isSelecting) { selection = emptyList() }

	fun toggle(item: DownloadItemModel) {
		val id = item.selectionId
		selection = if (id in selection) selection - id else selection + id
	}

	val actions = object : DownloadActions by listener {
		override fun onClick(item: DownloadItemModel) {
			if (isSelecting) toggle(item) else listener.onClick(item)
		}

		override fun onLongClick(item: DownloadItemModel) = toggle(item)

		override fun onExpand(item: DownloadItemModel) {
			if (isSelecting) toggle(item) else listener.onExpand(item)
		}
	}
	val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

	Box(Modifier.fillMaxSize()) {
		SourceScreen(
			title = if (isSelecting) {
				stringResource(R.string.deck_selected_count, selected.size)
			} else {
				stringResource(R.string.downloads)
			},
			onBack = { if (isSelecting) selection = emptyList() else listener.onBack() },
			actions = {
				if (isSelecting) {
					HeaderButton(R.drawable.ic_select_group, stringResource(android.R.string.selectAll)) {
						selection = downloads.map { it.selectionId }
					}
				} else {
					if (hasActiveWorks) {
						HeaderButton(R.drawable.ic_action_pause, stringResource(R.string.pause)) {
							listener.onPauseAll()
						}
					}
					if (hasPausedWorks) {
						HeaderButton(R.drawable.ic_action_resume, stringResource(R.string.resume)) {
							listener.onResumeAll()
						}
					}
					HeaderButton(R.drawable.ic_tune, stringResource(R.string.settings)) { listener.onSettings() }
					Box {
						HeaderButton(R.drawable.ic_more_vert, stringResource(R.string.more)) { isMenuOpen = true }
						val menu = buildList {
							if (hasCancellableWorks) {
								add(
									LibraryMenuItem(stringResource(R.string.cancel_all)) {
										confirmation = Confirmation.CANCEL_ALL
									},
								)
							}
							add(
								LibraryMenuItem(stringResource(R.string.remove_completed)) {
									confirmation = Confirmation.REMOVE_COMPLETED
								},
							)
						}
						LibraryMenu(menu, isMenuOpen) { isMenuOpen = false }
					}
				}
			},
		) {
			val bottom = bottomInset + if (isSelecting) SelectionBarHeight + 24.dp else 16.dp
			DownloadsList(items, selection, actions, PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = bottom))
		}
		if (isSelecting) {
			SelectionBar(
				selected = selected,
				listener = listener,
				onDone = { selection = emptyList() },
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.padding(bottom = bottomInset + 12.dp),
			)
		}
	}
	when (confirmation) {
		Confirmation.CANCEL_ALL -> ConfirmDialog(
			title = stringResource(R.string.cancel_all),
			text = stringResource(R.string.cancel_all_downloads_confirm),
			action = stringResource(R.string.confirm),
			onConfirm = {
				confirmation = null
				listener.onCancelAll()
			},
			onDismiss = { confirmation = null },
		)

		Confirmation.REMOVE_COMPLETED -> ConfirmDialog(
			title = stringResource(R.string.remove_completed),
			text = stringResource(R.string.remove_completed_downloads_confirm),
			action = stringResource(R.string.clear),
			onConfirm = {
				confirmation = null
				listener.onRemoveCompleted()
			},
			onDismiss = { confirmation = null },
		)

		null -> Unit
	}
}

@Composable
private fun DownloadsList(
	items: List<ListModel>,
	selection: List<Long>,
	actions: DownloadActions,
	contentPadding: PaddingValues,
) {
	val window = LocalConfiguration.current
	val (now, others) = remember(items) { items.partition { it is DownloadItemModel && it.group.isAlone } }
	Row(
		Modifier
			.fillMaxSize()
			.glassSource(),
	) {
		// What runs or needs an answer stays in sight beside the longer lists
		if (now.isNotEmpty() && others.isNotEmpty() && hasRoomForPane(window.screenWidthDp, window.screenHeightDp)) {
			DownloadsColumn(now, selection, actions, contentPadding, Modifier.weight(1f))
			DownloadsColumn(others, selection, actions, contentPadding, Modifier.weight(1f))
		} else {
			DownloadsColumn(items, selection, actions, contentPadding, Modifier.weight(1f))
		}
	}
}

/** A running or stopped download has a card of its own, the others are joined with their neighbors. */
private val DownloadGroup.isAlone: Boolean
	get() = this == DownloadGroup.ACTIVE || this == DownloadGroup.STOPPED

@Composable
private fun DownloadsColumn(
	items: List<ListModel>,
	selection: List<Long>,
	actions: DownloadActions,
	contentPadding: PaddingValues,
	modifier: Modifier,
) {
	val context = LocalContext.current
	LazyColumn(
		modifier = modifier.fillMaxHeight(),
		contentPadding = contentPadding,
		verticalArrangement = Arrangement.spacedBy(3.dp),
	) {
		itemsIndexed(
			items = items,
			key = { index, item ->
				when (item) {
					is DownloadItemModel -> item.id.toString()
					// A header is told apart by the download that follows it
					is ListHeader -> "header-" + (items.getOrNull(index + 1) as? DownloadItemModel)?.id
					else -> item.javaClass.name
				}
			},
		) { index, item ->
			when (item) {
				is DownloadItemModel -> {
					val group = item.group
					val isAlone = group.isAlone
					val isFirst = isAlone || (items.getOrNull(index - 1) as? DownloadItemModel)?.group != group
					val isLast = isAlone || (items.getOrNull(index + 1) as? DownloadItemModel)?.group != group
					DownloadCard(
						item = item,
						shape = if (group == DownloadGroup.ACTIVE) {
							Corners(40.dp).toShape()
						} else {
							Corners(
								topStart = if (isFirst) 26.dp else 10.dp,
								topEnd = if (isFirst) 26.dp else 10.dp,
								bottomEnd = if (isLast) 26.dp else 10.dp,
								bottomStart = if (isLast) 26.dp else 10.dp,
							).toShape()
						},
						isSelected = item.selectionId in selection,
						actions = actions,
						// With the spacing of the list this makes the gap between cards
						modifier = Modifier.padding(top = if (isAlone && index > 0) 9.dp else 0.dp),
					)
				}

				is ListHeader -> SectionTitle(
					text = item.getText(context)?.toString().orEmpty(),
					// With the spacing of the list: 22 above the title and 8 below it
					modifier = Modifier.padding(top = 19.dp, bottom = 5.dp),
				)

				is LoadingState -> LoadingMark(Modifier.fillParentMaxSize())
				is EmptyState -> EmptyDeck(
					state = item,
					firstCoverAction = null,
					onAction = {},
					modifier = Modifier.fillParentMaxSize(),
				)

				else -> Unit
			}
		}
	}
}

@Composable
private fun SelectionBar(
	selected: List<DownloadItemModel>,
	listener: DownloadsListener,
	onDone: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val ids = selected.mapTo(HashSet()) { it.selectionId }
	val buttons = selectionButtons(selected)
	val isRemovable = canRemove(selected)
	// Running and finished downloads have no action in common
	if (buttons == DownloadButtons() && !isRemovable) {
		return
	}

	fun run(action: (Set<Long>) -> Unit) {
		action(ids)
		onDone()
	}

	GlassSurface(shape = CircleShape, modifier = modifier) {
		Row(
			modifier = Modifier
				.height(SelectionBarHeight)
				.padding(horizontal = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(20.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (buttons.resume) {
				HeaderButton(R.drawable.ic_action_resume, stringResource(R.string.resume)) {
					run(listener::onResumeSelected)
				}
			}
			if (buttons.pause) {
				HeaderButton(R.drawable.ic_action_pause, stringResource(R.string.pause)) {
					run(listener::onPauseSelected)
				}
			}
			if (buttons.cancel) {
				HeaderButton(R.drawable.ic_cancel_multiple, stringResource(android.R.string.cancel)) {
					run(listener::onCancelSelected)
				}
			}
			if (isRemovable) {
				HeaderButton(R.drawable.ic_delete, stringResource(R.string.remove)) {
					run(listener::onRemoveSelected)
				}
			}
		}
	}
}
