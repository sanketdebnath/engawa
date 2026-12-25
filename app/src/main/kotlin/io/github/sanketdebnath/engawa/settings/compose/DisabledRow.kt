package io.github.sanketdebnath.engawa.settings.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.RowTitleStyle

/** Stands for a row that another setting has turned off, for the rows that cannot be disabled. */
@Composable
fun DisabledRow(title: String, support: String?, corners: Corners, modifier: Modifier = Modifier) {
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.alpha(DISABLED_ALPHA)
			.semantics(mergeDescendants = true) { disabled() },
		shape = corners.toShape(),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(horizontal = 16.dp, vertical = 11.dp),
			verticalArrangement = Arrangement.spacedBy(2.dp),
		) {
			Text(title, style = RowTitleStyle)
			if (support != null) {
				Text(support, style = MaterialTheme.typography.bodyMedium)
			}
		}
	}
}
