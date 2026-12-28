package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val CardShape = RoundedCornerShape(40.dp)

/** The outline of a cover where the first one will be. */
@Composable
fun EmptyDeck(state: EmptyState, onAction: () -> Unit) {
	val top = TitleBarHeight + 80.dp
	BoxWithConstraints(Modifier.fillMaxSize().padding(top = top, bottom = 40.dp), Alignment.Center) {
		val cardHeight = min(473.dp, maxHeight - 40.dp)
		Row(
			horizontalArrangement = Arrangement.spacedBy(cardHeight * 0.34f),
			verticalAlignment = Alignment.CenterVertically,
		) {
			EmptyCards(cardHeight, state.icon)
			Column(Modifier.width(320.dp)) {
				Text(stringResource(state.textPrimary), style = MaterialTheme.typography.headlineLarge)
				state.textSecondary?.let {
					Text(
						stringResource(it),
						modifier = Modifier.padding(top = 12.dp),
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						style = MaterialTheme.typography.bodyLarge,
					)
				}
				state.action?.let {
					PrimaryButton(stringResource(it), onAction, Modifier.fillMaxWidth().padding(top = 24.dp))
				}
			}
		}
	}
}

/** A card that looks out from behind another one of this height. */
@Composable
fun CardOutline(height: Dp) = Box(
	Modifier
		.offset(x = height * 0.18f)
		.rotate(7f)
		.size(height * COVER_RATIO * 0.93f, height * 0.93f)
		.alpha(0.6f)
		.border(3.dp, MaterialTheme.colorScheme.surfaceContainerHighest, CardShape),
)

@Composable
private fun EmptyCards(height: Dp, icon: DrawableResource?) = Box {
	CardOutline(height)
	EmptyCard(height, icon ?: Res.drawable.ic_search)
}

@Composable
fun EmptyCard(height: Dp, icon: DrawableResource) {
	val colors = MaterialTheme.colorScheme
	Box(
		Modifier
			.size(height * COVER_RATIO, height)
			.background(colors.surface, CardShape)
			.border(3.dp, colors.surfaceContainerHighest, CardShape),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			painterResource(icon),
			contentDescription = null,
			modifier = Modifier.size(72.dp),
			tint = colors.onSurfaceVariant,
		)
	}
}
