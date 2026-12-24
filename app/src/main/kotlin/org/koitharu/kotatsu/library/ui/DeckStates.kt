package org.koitharu.kotatsu.library.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.ui.compose.DeckCardShape
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.explore.ui.FannedCovers
import org.koitharu.kotatsu.explore.ui.SourceMark
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.list.ui.model.ErrorState
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val SILENT_ALPHA = 0.65f
private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Below this height the text and buttons need all the room there is. */
private val MinHeightWithCard = 420.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingMark(modifier: Modifier = Modifier) {
	Box(modifier, contentAlignment = Alignment.Center) {
		LoadingIndicator(color = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

/** The shape of a Deck whose list is still on its way, so that nothing jumps when it arrives. */
@Composable
fun LoadingDeck(modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp)
			.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		// The same shares of the height as the Deck: card, caption, actions and the strip of small covers
		Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
			Box(
				Modifier
					.heightIn(max = 392.dp)
					.aspectRatio(274f / 392f, matchHeightConstraintsFirst = true)
					.background(colors.surfaceContainerHigh, DeckCardShape),
			)
		}
		Box(
			Modifier
				.padding(top = 16.dp)
				.size(200.dp, 24.dp)
				.background(colors.surfaceContainerHigh, CircleShape),
		)
		Box(
			Modifier
				.padding(top = 10.dp)
				.size(130.dp, 16.dp)
				.background(colors.surfaceContainerLow, CircleShape),
		)
		Box(
			Modifier
				.padding(top = 20.dp, bottom = 76.dp)
				.fillMaxWidth()
				.height(64.dp)
				.background(colors.surfaceContainerHigh, CircleShape),
		)
	}
}

/** [firstCoverAction] replaces the message when nothing was ever added, so an empty app says where to start. */
@Composable
fun EmptyDeck(
	state: EmptyState,
	firstCoverAction: (() -> Unit)?,
	onAction: () -> Unit,
	modifier: Modifier = Modifier,
) {
	if (firstCoverAction != null) {
		OutlinedDeck(
			icon = R.drawable.ic_add,
			title = stringResource(R.string.deck_first_cover),
			text = stringResource(R.string.deck_first_cover_hint),
			action = stringResource(R.string.deck_explore_sources),
			onAction = firstCoverAction,
			modifier = modifier,
		)
	} else {
		OutlinedDeck(
			icon = R.drawable.ic_search,
			title = stringResource(state.textPrimary),
			text = if (state.textSecondary != 0) stringResource(state.textSecondary) else "",
			action = if (state.actionStringRes != 0) stringResource(state.actionStringRes) else null,
			onAction = onAction,
			modifier = modifier,
		)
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
		icon = R.drawable.ic_alert_outline,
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
) {
	DeckMessage(
		title = stringResource(R.string.browse_not_answering, source.getTitle(LocalContext.current)),
		text = state.exception.getDisplayMessage(LocalResources.current),
		action = if (state.canRetry) stringResource(state.buttonText) else null,
		onAction = onRetry,
		secondaryAction = if (state.secondaryButtonText != 0) stringResource(state.secondaryButtonText) else null,
		onSecondaryAction = onSecondary,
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

@Composable
internal fun OutlinedDeck(
	@DrawableRes icon: Int,
	title: String,
	text: String,
	action: String?,
	onAction: () -> Unit,
	modifier: Modifier,
	secondaryAction: String? = null,
	onSecondaryAction: () -> Unit = {},
) = DeckMessage(title, text, action, onAction, secondaryAction, onSecondaryAction, modifier) {
	Box(
		modifier = Modifier
			.fillMaxSize()
			.border(3.dp, MaterialTheme.colorScheme.secondaryContainer, DeckCardShape),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			painter = painterResource(icon),
			contentDescription = null,
			modifier = Modifier.size(88.dp),
			tint = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

/** A [card] in the place of the Deck, what it means and what to do about it. */
@Composable
private fun DeckMessage(
	title: String,
	text: String,
	action: String?,
	onAction: () -> Unit,
	secondaryAction: String?,
	onSecondaryAction: () -> Unit,
	modifier: Modifier,
	card: @Composable () -> Unit,
) {
	BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
		val hasRoomForCard = maxHeight >= MinHeightWithCard
		Column(
			modifier = Modifier
				.then(if (hasRoomForCard) Modifier.fillMaxSize() else Modifier.verticalScroll(rememberScrollState()))
				.padding(horizontal = 24.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
		) {
			if (hasRoomForCard) {
				Box(
					Modifier
						.weight(1f, fill = false)
						.heightIn(max = 392.dp)
						.aspectRatio(274f / 392f, matchHeightConstraintsFirst = true),
				) { card() }
			}
			Column(
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
				Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
			}
			if (action != null || secondaryAction != null) {
				Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
					if (action != null) {
						PrimaryButton(action, onAction, Modifier.fillMaxWidth())
					}
					if (secondaryAction != null) {
						TonalButton(secondaryAction, onSecondaryAction, Modifier.fillMaxWidth())
					}
				}
			}
		}
	}
}
