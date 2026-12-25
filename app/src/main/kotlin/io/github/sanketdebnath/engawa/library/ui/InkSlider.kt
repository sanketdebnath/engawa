package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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

/**
 * A slider in ink, because orange is kept for the next action.
 *
 * @param valueText the chosen value as the reader sees it
 * @param isValueShown false where the value already stands elsewhere, so it is only spoken
 */
@Composable
fun InkSlider(
	value: Float,
	range: ClosedFloatingPointRange<Float>,
	label: String,
	valueText: String,
	onChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
	steps: Int = 0,
	onChangeFinished: (() -> Unit)? = null,
	isEnabled: Boolean = true,
	isValueShown: Boolean = true,
) {
	val slider: @Composable (Modifier) -> Unit = { sliderModifier ->
		Slider(
			value = value,
			onValueChange = onChange,
			modifier = sliderModifier.semantics {
				contentDescription = label
				stateDescription = valueText
			},
			enabled = isEnabled,
			valueRange = range,
			steps = steps,
			onValueChangeFinished = onChangeFinished,
			colors = inkSliderColors(),
		)
	}
	if (isValueShown) {
		ValueRow(valueText, modifier, slider)
	} else {
		slider(modifier)
	}
}

@Composable
fun InkRangeSlider(
	value: ClosedFloatingPointRange<Float>,
	range: ClosedFloatingPointRange<Float>,
	label: String,
	valueText: String,
	onChange: (ClosedFloatingPointRange<Float>) -> Unit,
	modifier: Modifier = Modifier,
	onChangeFinished: () -> Unit = {},
) = ValueRow(valueText, modifier) { sliderModifier ->
	RangeSlider(
		value = value,
		onValueChange = onChange,
		modifier = sliderModifier.semantics {
			contentDescription = label
			stateDescription = valueText
		},
		valueRange = range,
		onValueChangeFinished = onChangeFinished,
		colors = inkSliderColors(),
	)
}

@Composable
private fun ValueRow(valueText: String, modifier: Modifier, slider: @Composable (Modifier) -> Unit) {
	Row(
		modifier = modifier,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		slider(Modifier.weight(1f))
		Text(
			text = valueText,
			modifier = Modifier.widthIn(min = 44.dp),
			style = MaterialTheme.typography.labelLarge,
			textAlign = TextAlign.End,
		)
	}
}

@Composable
private fun inkSliderColors() = SliderDefaults.colors(
	thumbColor = MaterialTheme.colorScheme.onSurface,
	activeTrackColor = MaterialTheme.colorScheme.onSurface,
	activeTickColor = Color.Transparent,
	inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer,
	inactiveTickColor = Color.Transparent,
	disabledActiveTickColor = Color.Transparent,
	disabledInactiveTickColor = Color.Transparent,
)
