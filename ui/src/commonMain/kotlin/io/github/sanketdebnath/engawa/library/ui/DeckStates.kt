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
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.ui.compose.errorText
import io.github.sanketdebnath.engawa.explore.ui.FannedCovers
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.browse_not_answering
import io.github.sanketdebnath.engawa.ui.resources.deck_explore_sources
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.ic_alert_outline
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.offline_read_saved
import io.github.sanketdebnath.engawa.ui.resources.offline_saved_count
import io.github.sanketdebnath.engawa.ui.resources.offline_title
import io.github.sanketdebnath.engawa.ui.resources.source_find_elsewhere
import io.github.sanketdebnath.engawa.ui.resources.try_again
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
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
	val explore = firstCoverAction.takeIf { state.action == null }
	val action = state.action ?: Res.string.deck_explore_sources.takeIf { explore != null }
	OutlinedDeck(
		icon = painterResource(state.icon ?: Res.drawable.ic_search),
		title = stringResource(state.textPrimary),
		text = state.textSecondary?.let { stringResource(it) }.orEmpty(),
		action = action?.let { stringResource(it) },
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
	val retry = stringResource(Res.string.try_again)
	DeckMessage(
		title = stringResource(Res.string.offline_title),
		text = if (hasSaved) pluralStringResource(Res.plurals.offline_saved_count, savedCount, savedCount) else "",
		action = if (hasSaved) stringResource(Res.string.offline_read_saved) else retry,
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
		icon = painterResource(Res.drawable.ic_alert_outline),
		title = stringResource(Res.string.deck_load_failed),
		text = errorText(state.exception),
		action = if (state.canRetry) stringResource(state.buttonText) else null,
		onAction = onRetry,
		modifier = modifier,
		secondaryAction = state.secondaryButtonText?.let { stringResource(it) },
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
	val website = state.secondaryButtonText?.let { stringResource(it) }
	val elsewhere = if (onFindElsewhere != null) stringResource(Res.string.source_find_elsewhere) else null
	DeckMessage(
		title = stringResource(Res.string.browse_not_answering, source.displayTitle()),
		text = errorText(state.exception),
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
