package io.github.sanketdebnath.engawa.settings.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.reader.domain.TapGridArea
import io.github.sanketdebnath.engawa.reader.ui.tapgrid.TapAction
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog

private const val COLUMNS = 3

/** Lets the page show through and keeps the names readable on any page. */
private const val ZONE_ALPHA = 0.9f
private const val PAGE_ALPHA = 0.4f

/** @param page the manga whose cover stands for the page behind the zones */
@Composable
fun TapGridScreen(viewModel: ReaderTapGridConfigViewModel, page: Manga?, onBack: () -> Unit) {
	val content by viewModel.content.collectAsStateWithLifecycle()
	var selectedArea by rememberSaveable { mutableStateOf<TapGridArea?>(null) }
	var isLongTap by rememberSaveable { mutableStateOf(false) }
	var isResetAsked by rememberSaveable { mutableStateOf(false) }
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
			Row(
				modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = onBack)
				Text(
					text = stringResource(R.string.settings_tap_zones),
					modifier = Modifier
						.weight(1f)
						.semantics { heading() },
					style = MaterialTheme.typography.titleLarge,
				)
				HeaderButton(R.drawable.ic_restart, stringResource(R.string.reset)) { isResetAsked = true }
			}
			Box(Modifier.weight(1f)) {
				if (page != null) {
					Cover(
						manga = page,
						coverUrl = page.largeCoverUrl ?: page.coverUrl,
						modifier = Modifier
							.fillMaxSize()
							.padding(vertical = 32.dp)
							.alpha(PAGE_ALPHA),
					)
				}
				Zones(content) { area, isLong ->
					selectedArea = area
					isLongTap = isLong
				}
			}
			Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Text(
					text = stringResource(R.string.settings_tap_hint),
					modifier = Modifier.fillMaxWidth(),
					style = MaterialTheme.typography.bodyMedium,
					textAlign = TextAlign.Center,
				)
				TonalButton(stringResource(R.string.disable_all), viewModel::disableAll, Modifier.fillMaxWidth())
			}
		}
	}
	selectedArea?.let { area ->
		val actions = content[area]
		ActionDialog(
			title = stringResource(if (isLongTap) R.string.long_tap_action else R.string.tap_action),
			selected = if (isLongTap) actions?.longTapAction else actions?.tapAction,
			onSelect = {
				viewModel.setTapAction(area, isLongTap, it)
				selectedArea = null
			},
			onDismiss = { selectedArea = null },
		)
	}
	if (isResetAsked) {
		ConfirmDialog(
			title = stringResource(R.string.reader_actions),
			text = stringResource(R.string.config_reset_confirm),
			action = stringResource(R.string.reset),
			onConfirm = {
				isResetAsked = false
				viewModel.reset()
			},
			onDismiss = { isResetAsked = false },
		)
	}
}

@Composable
private fun Zones(
	content: Map<TapGridArea, ReaderTapGridConfigViewModel.TapActions>,
	onSelect: (TapGridArea, isLongTap: Boolean) -> Unit,
) {
	Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
		val rows = TapGridArea.entries.chunked(COLUMNS)
		rows.forEachIndexed { row, areas ->
			Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
				areas.forEachIndexed { column, area ->
					// The four zones in the corners of the screen are rounder
					val isCorner = (row == 0 || row == rows.lastIndex) && (column == 0 || column == areas.lastIndex)
					Zone(
						corner = if (isCorner) 30.dp else 12.dp,
						actions = content[area],
						onTap = { onSelect(area, false) },
						onLongTap = { onSelect(area, true) },
					)
				}
			}
		}
	}
}

@Composable
private fun RowScope.Zone(
	corner: Dp,
	actions: ReaderTapGridConfigViewModel.TapActions?,
	onTap: () -> Unit,
	onLongTap: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val shape = RoundedCornerShape(corner)
	Surface(
		modifier = Modifier
			.weight(1f)
			.fillMaxHeight()
			.clip(shape)
			.combinedClickable(
				onClickLabel = stringResource(R.string.tap_action),
				onLongClickLabel = stringResource(R.string.long_tap_action),
				onLongClick = onLongTap,
				onClick = onTap,
			),
		shape = shape,
		color = colors.surfaceContainer.copy(alpha = ZONE_ALPHA),
		contentColor = colors.onSurface,
		border = BorderStroke(1.dp, colors.outlineVariant),
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(8.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
		) {
			actions?.tapAction?.let { ZoneIcon(it) }
			Text(
				text = stringResource(actions?.tapAction?.nameStringResId ?: R.string.none),
				style = MaterialTheme.typography.labelLarge,
				textAlign = TextAlign.Center,
			)
			actions?.longTapAction?.let {
				Text(
					text = stringResource(R.string.reader_tap_hold, stringResource(it.nameStringResId)),
					style = MaterialTheme.typography.bodySmall,
					textAlign = TextAlign.Center,
				)
			}
		}
	}
}

@Composable
private fun ZoneIcon(action: TapAction) {
	val icon = when (action) {
		TapAction.PAGE_NEXT, TapAction.PAGE_PREV -> R.drawable.ic_chevron_right
		TapAction.CHAPTER_NEXT -> R.drawable.ic_next
		TapAction.CHAPTER_PREV -> R.drawable.ic_prev
		TapAction.TOGGLE_UI -> R.drawable.ic_tap
		TapAction.SHOW_MENU -> R.drawable.ic_tune
	}
	Icon(
		painter = painterResource(icon),
		contentDescription = null,
		// There is no arrow to the left of its own
		modifier = if (action == TapAction.PAGE_PREV) Modifier.graphicsLayer { scaleX = -1f } else Modifier,
	)
}

@Composable
private fun ActionDialog(title: String, selected: TapAction?, onSelect: (TapAction?) -> Unit, onDismiss: () -> Unit) {
	val choices: List<TapAction?> = listOf(null) + TapAction.entries
	EngawaDialog(
		title = title,
		onDismiss = onDismiss,
		buttons = { DialogButton(stringResource(android.R.string.cancel), onClick = onDismiss) },
	) {
		Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
			choices.forEach { action ->
				ChoiceChip(
					title = stringResource(action?.nameStringResId ?: R.string.none),
					isSelected = action == selected,
					onClick = { onSelect(action) },
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}
