package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.empty_favourites
import io.github.sanketdebnath.engawa.desktop.resources.empty_favourites_text
import io.github.sanketdebnath.engawa.desktop.resources.empty_history
import io.github.sanketdebnath.engawa.desktop.resources.empty_history_text
import io.github.sanketdebnath.engawa.desktop.resources.explore_sources
import org.jetbrains.compose.resources.stringResource

private val CardShape = RoundedCornerShape(40.dp)

/** The outline of a cover where the first one will be. */
@Composable
fun EmptyDeck(section: Section, onExplore: () -> Unit) {
	val isHistory = section == Section.HISTORY
	Box(Modifier.fillMaxSize().padding(start = RailWidth, top = TitleBarHeight)) {
		Text(
			stringResource(section.title),
			modifier = Modifier.padding(start = 28.dp, top = 21.dp),
			style = MaterialTheme.typography.headlineLarge,
		)
		BoxWithConstraints(Modifier.fillMaxSize().padding(top = 80.dp, bottom = 40.dp), Alignment.Center) {
			val cardHeight = min(473.dp, maxHeight - 40.dp)
			Row(
				horizontalArrangement = Arrangement.spacedBy(cardHeight * 0.34f),
				verticalAlignment = Alignment.CenterVertically,
			) {
				EmptyCards(cardHeight)
				Column(Modifier.width(320.dp)) {
					Text(
						stringResource(if (isHistory) Res.string.empty_history else Res.string.empty_favourites),
						style = MaterialTheme.typography.headlineLarge,
					)
					Text(
						stringResource(if (isHistory) Res.string.empty_history_text else Res.string.empty_favourites_text),
						modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						style = MaterialTheme.typography.bodyLarge,
					)
					PrimaryButton(stringResource(Res.string.explore_sources), onExplore, Modifier.fillMaxWidth())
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
private fun EmptyCards(height: Dp) {
	val colors = MaterialTheme.colorScheme
	Box {
		CardOutline(height)
		Box(
			Modifier
				.size(height * COVER_RATIO, height)
				.background(colors.surface, CardShape)
				.border(3.dp, colors.surfaceContainerHighest, CardShape),
			contentAlignment = Alignment.Center,
		) {
			Canvas(Modifier.size(44.dp)) {
				val middle = size.width / 2
				val width = 8.dp.toPx()
				drawLine(colors.onSurfaceVariant, Offset(0f, middle), Offset(size.width, middle), width, StrokeCap.Round)
				drawLine(colors.onSurfaceVariant, Offset(middle, 0f), Offset(middle, size.height), width, StrokeCap.Round)
			}
		}
	}
}
