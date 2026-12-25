package io.github.sanketdebnath.engawa.reader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.library.ui.InkSlider

/** A slider that stands among other rows in a joined group. */
@Composable
fun SliderRow(
	title: String,
	value: Float,
	range: ClosedFloatingPointRange<Float>,
	valueText: String,
	corners: Corners,
	onChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
	isEnabled: Boolean = true,
	color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = corners.toShape(),
		color = color,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Column(Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
			Text(title, style = MaterialTheme.typography.titleSmall)
			InkSlider(value, range, title, valueText, onChange, isEnabled = isEnabled)
		}
	}
}
