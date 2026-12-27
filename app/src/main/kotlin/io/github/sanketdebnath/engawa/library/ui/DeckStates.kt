package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.explore.ui.FannedCovers
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val SILENT_ALPHA = 0.65f
private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** [firstCoverAction] is offered when the state has no action of its own, so an empty app says where to start. */
@Composable
fun EmptyDeck(
	state: EmptyState,
	firstCoverAction: (() -> Unit)?,
	onAction: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val explore = firstCoverAction.takeIf { state.actionStringRes == 0 }
	OutlinedDeck(
		icon = painterResource(if (state.icon != 0) state.icon else R.drawable.ic_search),
		title = stringResource(state.textPrimary),
		text = if (state.textSecondary != 0) stringResource(state.textSecondary) else "",
		action = when {
			state.actionStringRes != 0 -> stringResource(state.actionStringRes)
			explore != null -> stringResource(R.string.deck_explore_sources)
			else -> null
		},
		onAction = explore ?: onAction,
		modifier = modifier,
	)
}

/** No connection says nothing about the source, so its card keeps its colour, unlike a silent one. */
@Composable
fun OfflineSource(
	source: MangaSource,
	covers: List<String>,
	savedCount: Int,
	onReadSaved: () -> Unit,
	onRetry: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val hasSaved = savedCount > 0
	val retry = stringResource(R.string.try_again)
	DeckMessage(
		title = stringResource(R.string.offline_title),
		text = if (hasSaved) pluralStringResource(R.plurals.offline_saved_count, savedCount, savedCount) else "",
		action = if (hasSaved) stringResource(R.string.offline_read_saved) else retry,
		onAction = if (hasSaved) onReadSaved else onRetry,
		secondaryAction = retry.takeIf { hasSaved },
		onSecondaryAction = onRetry,
		modifier = modifier,
	) {
		SourceCovers(source, covers)
	}
}

@Composable
private fun SourceCovers(source: MangaSource, covers: List<String>, modifier: Modifier = Modifier) {
	BoxWithConstraints(
		modifier = modifier
			.fillMaxSize()
			.background(source.cardColor(), DeckCardShape)
			.clip(DeckCardShape),
		contentAlignment = Alignment.Center,
	) {
		if (covers.isEmpty()) {
			SourceMark(source, 96.dp, background = Color.White.copy(alpha = 0.14f))
		} else {
			FannedCovers(source, covers, maxWidth * 0.52f)
		}
	}
}

@Composable
fun FailedDeck(
	state: ErrorState,
	onRetry: () -> Unit,
	modifier: Modifier = Modifier,
	onSecondary: () -> Unit = {},
) {
	OutlinedDeck(
		icon = painterResource(R.drawable.ic_alert_outline),
		title = stringResource(R.string.deck_load_failed),
		text = state.exception.getDisplayMessage(LocalResources.current),
		action = if (state.canRetry) stringResource(state.buttonText) else null,
		onAction = onRetry,
		modifier = modifier,
		secondaryAction = if (state.secondaryButtonText != 0) stringResource(state.secondaryButtonText) else null,
		onSecondaryAction = onSecondary,
	)
}

/** A source that cannot be reached keeps its covers, but loses its colour. */
@Composable
fun SilentSource(
	source: MangaSource,
	covers: List<String>,
	state: ErrorState,
	onRetry: () -> Unit,
	onSecondary: () -> Unit,
	modifier: Modifier = Modifier,
	onFindElsewhere: (() -> Unit)? = null,
) {
	val website = if (state.secondaryButtonText != 0) stringResource(state.secondaryButtonText) else null
	val elsewhere = if (onFindElsewhere != null) stringResource(R.string.source_find_elsewhere) else null
	DeckMessage(
		title = stringResource(R.string.browse_not_answering, source.getTitle(LocalContext.current)),
		text = state.exception.getDisplayMessage(LocalResources.current),
		action = if (state.canRetry) stringResource(state.buttonText) else null,
		onAction = onRetry,
		secondaryAction = elsewhere ?: website,
		onSecondaryAction = onFindElsewhere ?: onSecondary,
		thirdAction = website.takeIf { elsewhere != null },
		onThirdAction = onSecondary,
		modifier = modifier,
	) {
		BoxWithConstraints(
			modifier = Modifier
				.fillMaxSize()
				.graphicsLayer {
					colorFilter = GrayFilter
					alpha = SILENT_ALPHA
				}
				.background(MaterialTheme.colorScheme.secondaryContainer, DeckCardShape)
				.clip(DeckCardShape),
			contentAlignment = Alignment.Center,
		) {
			if (covers.isEmpty()) {
				SourceMark(source, 96.dp)
			} else {
				FannedCovers(source, covers, maxWidth * 0.52f)
			}
		}
	}
}
