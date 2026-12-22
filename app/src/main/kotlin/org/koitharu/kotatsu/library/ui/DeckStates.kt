package org.koitharu.kotatsu.library.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.list.ui.model.ErrorState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingMark(modifier: Modifier = Modifier) {
	Box(modifier, contentAlignment = Alignment.Center) {
		LoadingIndicator(color = MaterialTheme.colorScheme.onSurfaceVariant)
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
fun FailedDeck(state: ErrorState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
	OutlinedDeck(
		icon = R.drawable.ic_alert_outline,
		title = stringResource(R.string.deck_load_failed),
		text = state.exception.getDisplayMessage(LocalResources.current),
		action = if (state.canRetry) stringResource(state.buttonText) else null,
		onAction = onRetry,
		modifier = modifier,
	)
}

@Composable
private fun OutlinedDeck(
	@DrawableRes icon: Int,
	title: String,
	text: String,
	action: String?,
	onAction: () -> Unit,
	modifier: Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
	) {
		Box(
			modifier = Modifier
				.weight(1f, fill = false)
				.heightIn(max = 392.dp)
				.aspectRatio(274f / 392f, matchHeightConstraintsFirst = true)
				.border(3.dp, MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(40.dp)),
			contentAlignment = Alignment.Center,
		) {
			Icon(
				painter = painterResource(icon),
				contentDescription = null,
				modifier = Modifier.size(80.dp),
				tint = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
			Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
		}
		if (action != null) {
			PressableSurface(
				onClick = onAction,
				corners = Corners(32.dp),
				color = MaterialTheme.colorScheme.primary,
				modifier = Modifier
					.fillMaxWidth()
					.height(64.dp),
			) {
				Box(contentAlignment = Alignment.Center) {
					Text(action, style = MaterialTheme.typography.titleMedium)
				}
			}
		}
	}
}
