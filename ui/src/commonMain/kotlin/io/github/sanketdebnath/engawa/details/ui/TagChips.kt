package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView

private val WarningOnPaper = Color(0xFFE65100)
private val WarningOnInk = Color(0xFFFB8C00)

@Composable
fun TagChips(tags: List<ChipsView.ChipModel>, onTagClick: (ChipsView.ChipModel) -> Unit) {
	FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
		for (tag in tags) {
			val title = tag.title.orEmpty()
			val onClick = { onTagClick(tag) }
			if (tag.isWarning) {
				WarningChip(title, onClick, Modifier.padding(bottom = 6.dp))
			} else {
				ChoiceChip(title, null, onClick, Modifier.padding(bottom = 6.dp))
			}
		}
	}
}

/** A genre on the warning list. [ChoiceChip] has no tint. */
@Composable
private fun WarningChip(title: String, onClick: () -> Unit, modifier: Modifier) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(16.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) WarningOnInk else WarningOnPaper,
		modifier = modifier,
	) {
		Box(
			modifier = Modifier
				.heightIn(min = 48.dp)
				.padding(horizontal = 18.dp, vertical = 6.dp),
			contentAlignment = Alignment.Center,
		) {
			Text(title, style = MaterialTheme.typography.labelLarge)
		}
	}
}
