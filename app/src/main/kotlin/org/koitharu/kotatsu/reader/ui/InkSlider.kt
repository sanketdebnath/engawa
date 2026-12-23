package org.koitharu.kotatsu.reader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.core.ui.compose.Corners

/** A slider in ink, because orange is kept for the next action. */
@Composable
fun InkSlider(
	value: Float,
	range: ClosedFloatingPointRange<Float>,
	label: String,
	valueText: String,
	onChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
	isEnabled: Boolean = true,
	steps: Int = 0,
	onChangeFinished: (() -> Unit)? = null,
) {
	val colors = MaterialTheme.colorScheme
	Slider(
		value = value,
		onValueChange = onChange,
		modifier = modifier.semantics {
			contentDescription = label
			stateDescription = valueText
		},
		enabled = isEnabled,
		valueRange = range,
		steps = steps,
		onValueChangeFinished = onChangeFinished,
		colors = SliderDefaults.colors(
			thumbColor = colors.onSurface,
			activeTrackColor = colors.onSurface,
			activeTickColor = Color.Transparent,
			inactiveTrackColor = colors.secondaryContainer,
			inactiveTickColor = Color.Transparent,
			disabledActiveTickColor = Color.Transparent,
			disabledInactiveTickColor = Color.Transparent,
		),
	)
}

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
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				InkSlider(value, range, title, valueText, onChange, Modifier.weight(1f), isEnabled)
				Text(
					text = valueText,
					modifier = Modifier.widthIn(min = 44.dp),
					style = MaterialTheme.typography.labelLarge,
					textAlign = TextAlign.End,
				)
			}
		}
	}
}
