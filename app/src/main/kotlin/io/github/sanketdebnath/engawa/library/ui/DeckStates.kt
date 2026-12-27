package io.github.sanketdebnath.engawa.library.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.ui.compose.MaxActionsWidth
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.deckCardSize
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.explore.ui.FannedCovers
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val SILENT_ALPHA = 0.65f
private const val PEEK_SCALE = 0.92f
private const val NEXT_CARD_TILT = 7f
private val PeekGap = 12.dp
private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Below this height the text and buttons need all the room there is. */
private val MinHeightWithCard = 420.dp

/** From this width on, the text stands beside the card. */
private val MinWidthBeside = 760.dp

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
			.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		// The same shares of the height as the Deck: card, caption, actions and the strip of small covers
		BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
			Box(
				Modifier
					.size(deckCardSize(maxWidth, maxHeight))
					.peekingCard(colors.surfaceContainerLow, Fill)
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
				.widthIn(max = MaxActionsWidth)
				.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 76.dp)
				.fillMaxWidth()
				.height(64.dp)
				.background(colors.surfaceContainerHigh, CircleShape),
		)
	}
}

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
		icon = if (state.icon != 0) state.icon else R.drawable.ic_search,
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

/** The next card of a Deck, past the edge of this one, so that nothing shifts when a real Deck arrives. */
private fun Modifier.peekingCard(color: Color, style: DrawStyle) = drawBehind {
	val card = size * PEEK_SCALE
	val gap = PeekGap.toPx()
	val left = if (layoutDirection == LayoutDirection.Ltr) size.width + gap else -gap - card.width
	val corner = 40.dp.toPx() * PEEK_SCALE
	drawRoundRect(
		color = color,
		topLeft = Offset(left, (size.height - card.height) / 2f),
		size = card,
		cornerRadius = CornerRadius(corner),
		style = style,
	)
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
) = DeckMessage(title, text, action, onAction, secondaryAction, onSecondaryAction, modifier) { isBeside ->
	val outline = MaterialTheme.colorScheme.secondaryContainer
	val next = outline.copy(alpha = 0.5f)
	if (isBeside) {
		// The next card would lie under the text, so it leans out from behind this one
		Box(
			Modifier
				.fillMaxSize()
				.offset(x = 48.dp)
				.rotate(NEXT_CARD_TILT)
				.border(3.dp, next, DeckCardShape),
		)
	}
	Box(
		modifier = Modifier
			.fillMaxSize()
			.then(
				if (isBeside) {
					Modifier.background(MaterialTheme.colorScheme.surface, DeckCardShape)
				} else {
					Modifier.peekingCard(next, Stroke(with(LocalDensity.current) { 3.dp.toPx() }))
				},
			)
			.border(3.dp, outline, DeckCardShape),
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
	thirdAction: String? = null,
	onThirdAction: () -> Unit = {},
	card: @Composable (isBeside: Boolean) -> Unit,
) {
	val words: @Composable (Alignment.Horizontal, TextAlign) -> Unit = { alignment, textAlign ->
		Column(horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = textAlign)
			if (text.isNotEmpty()) {
				Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = textAlign)
			}
		}
		if (action != null || secondaryAction != null) {
			Column(Modifier.widthIn(max = MaxActionsWidth), verticalArrangement = Arrangement.spacedBy(6.dp)) {
				if (action != null) {
					PrimaryButton(action, onAction, Modifier.fillMaxWidth())
				}
				if (secondaryAction != null) {
					TonalButton(secondaryAction, onSecondaryAction, Modifier.fillMaxWidth())
				}
				if (thirdAction != null) {
					TonalButton(thirdAction, onThirdAction, Modifier.fillMaxWidth())
				}
			}
		}
	}
	BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
		val hasRoomForCard = maxHeight >= MinHeightWithCard
		if (hasRoomForCard && maxWidth >= MinWidthBeside) {
			Row(
				modifier = Modifier.padding(horizontal = 24.dp),
				horizontalArrangement = Arrangement.spacedBy(72.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Box(Modifier.size(274.dp, 392.dp)) { card(true) }
				Column(
					modifier = Modifier
						.padding(start = 40.dp)
						.widthIn(max = 380.dp)
						.verticalScroll(rememberScrollState()),
					verticalArrangement = Arrangement.spacedBy(20.dp),
				) { words(Alignment.Start, TextAlign.Start) }
			}
			return@BoxWithConstraints
		}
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
				) { card(false) }
			}
			words(Alignment.CenterHorizontally, TextAlign.Center)
		}
	}
}
