package io.github.sanketdebnath.engawa.reader.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getLocalizedTitle
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderControl
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.details.ui.pager.ChaptersPagesSheet
import io.github.sanketdebnath.engawa.reader.ui.config.icon
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderUiState

private const val DISABLED_ALPHA = 0.38f

/** @param barModifier built anew for each of the floating pieces, while [modifier] is for the row that holds them */
@Composable
fun ReaderTopBar(
	uiState: ReaderUiState?,
	listener: ReaderChromeListener,
	modifier: Modifier,
	barModifier: @Composable () -> Modifier,
	trailing: @Composable () -> Unit,
) {
	Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		GlassSurface(CircleShape, barModifier()) {
			ReaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), listener::onBackClick)
		}
		Box(Modifier.weight(1f)) {
			ChapterPill(uiState, barModifier()) { listener.openChapters(ChaptersPagesSheet.TAB_CHAPTERS) }
		}
		trailing()
	}
}

@Composable
private fun ChapterPill(uiState: ReaderUiState?, modifier: Modifier, onClick: () -> Unit) {
	GlassSurface(CircleShape, modifier) {
		Row(
			modifier = Modifier
				.clickable(onClickLabel = stringResource(R.string.chapters), role = Role.Button, onClick = onClick)
				.heightIn(min = 48.dp)
				.padding(horizontal = 20.dp, vertical = 4.dp),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (uiState?.incognito == true) {
				Icon(painterResource(R.drawable.ic_incognito), stringResource(R.string.incognito_mode))
			}
			Column {
				Text(
					text = uiState?.run { chapter.getLocalizedTitle(LocalResources.current, chapterIndex) }
						?: stringResource(R.string.loading_),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				uiState?.mangaName?.let { name ->
					Text(
						text = name,
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
		}
	}
}

/** The buttons of the bar at the side. On a short and wide screen they lie in a row. */
@Composable
fun ReaderActions(
	controls: Set<ReaderControl>,
	mode: ReaderMode?,
	sources: ReaderChromeSources,
	controller: ReaderOverlayController,
	listener: ReaderChromeListener,
	isRow: Boolean,
) {
	val buttons: @Composable () -> Unit = {
		if (ReaderControl.PAGES_SHEET in controls) {
			PagesSheetButton(sources.settings) { listener.openChapters(tab = null) }
		}
		if (ReaderControl.SAVE_PAGE in controls) {
			ReaderButton(R.drawable.ic_save, stringResource(R.string.save_page), listener::onSavePageClick)
		}
		if (ReaderControl.BOOKMARK in controls) {
			BookmarkButton(sources.viewModel, listener)
		}
		ReaderButton(
			icon = mode?.icon ?: R.drawable.ic_reader_ltr,
			label = stringResource(R.string.read_mode),
			onClick = { controller.show(ReaderOverlay.READ_MODES) },
			modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
			isEnabled = mode != null,
		)
		if (ReaderControl.SCREEN_ROTATION in controls) {
			RotationButton(sources.orientationHelper, listener::toggleScreenOrientation)
		}
		if (ReaderControl.TIMER in controls) {
			TimerButton(sources.scrollTimer, listener)
		}
		ReaderButton(
			icon = R.drawable.ic_more_horiz,
			label = stringResource(R.string.options),
			onClick = listener::openMenu,
			longClickLabel = stringResource(R.string.reader_settings),
			onLongClick = listener::openReaderSettings,
		)
	}
	if (isRow) {
		Row(Modifier.padding(horizontal = 6.dp)) { buttons() }
	} else {
		Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { buttons() }
	}
}

@Composable
private fun PagesSheetButton(settings: AppSettings, onClick: () -> Unit) {
	val isPagesTab by remember(settings) {
		settings.observe(
			AppSettings.KEY_PAGES_TAB,
			AppSettings.KEY_DETAILS_TAB,
			AppSettings.KEY_DETAILS_LAST_TAB,
		).map { settings.defaultDetailsTab == ChaptersPagesSheet.TAB_PAGES }
	}.collectAsStateWithLifecycle(false)
	ReaderButton(
		icon = if (isPagesTab) R.drawable.ic_grid else R.drawable.ic_list,
		label = stringResource(if (isPagesTab) R.string.pages else R.string.chapters),
		onClick = onClick,
	)
}

@Composable
private fun BookmarkButton(viewModel: ReaderViewModel, listener: ReaderChromeListener) {
	val isAdded by viewModel.isBookmarkAdded.collectAsStateWithLifecycle()
	ReaderButton(
		icon = if (isAdded) R.drawable.ic_bookmark_added else R.drawable.ic_bookmark,
		label = stringResource(if (isAdded) R.string.bookmark_remove else R.string.bookmark_add),
		onClick = listener::onBookmarkClick,
		longClickLabel = stringResource(R.string.bookmarks),
		onLongClick = { listener.openChapters(ChaptersPagesSheet.TAB_BOOKMARKS) },
	)
}

@Composable
private fun RotationButton(orientationHelper: ScreenOrientationHelper, onClick: () -> Unit) {
	val isAutomatic by remember(orientationHelper) { orientationHelper.observeAutoOrientation() }
		.collectAsStateWithLifecycle(remember(orientationHelper) { orientationHelper.isAutoRotationEnabled })
	ReaderButton(
		icon = if (isAutomatic) R.drawable.ic_screen_rotation_lock else R.drawable.ic_screen_rotation,
		label = stringResource(if (isAutomatic) R.string.lock_screen_rotation else R.string.rotate_screen),
		onClick = onClick,
	)
}

@Composable
private fun TimerButton(scrollTimer: ScrollTimer, listener: ReaderChromeListener) {
	val isActive by scrollTimer.isActive.collectAsStateWithLifecycle()
	ReaderButton(
		icon = if (isActive) R.drawable.ic_timer_run else R.drawable.ic_timer,
		label = stringResource(R.string.automatic_scroll),
		onClick = { listener.onScrollTimerClick(isLongClick = false) },
		longClickLabel = stringResource(if (isActive) R.string.pause else R.string.reader_scroll_start),
		onLongClick = { listener.onScrollTimerClick(isLongClick = true) },
	)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReaderButton(
	@DrawableRes icon: Int,
	label: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	isEnabled: Boolean = true,
	longClickLabel: String? = null,
	onLongClick: (() -> Unit)? = null,
) {
	Box(
		modifier = modifier
			.size(48.dp)
			.clip(CircleShape)
			.combinedClickable(
				enabled = isEnabled,
				role = Role.Button,
				onLongClickLabel = longClickLabel,
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.alpha(if (isEnabled) 1f else DISABLED_ALPHA),
		contentAlignment = Alignment.Center,
	) {
		Icon(painterResource(icon), contentDescription = label)
	}
}
