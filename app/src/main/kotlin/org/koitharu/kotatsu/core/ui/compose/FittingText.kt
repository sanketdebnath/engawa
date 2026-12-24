package org.koitharu.kotatsu.core.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/** From here on a label and its value no longer fit side by side. */
private const val STACKED_FONT_SCALE = 1.3f

/** A size that does not follow the text size of the phone, for letters that are part of a picture. */
@Composable
fun Dp.asFixedText(): TextUnit = with(LocalDensity.current) { this@asFixedText.toSp() }

/** Lets text shrink before it is cut, but not below [smallest], which large text settings do not lower either. */
@Composable
fun shrinkToFit(style: TextStyle, smallest: Dp = 12.dp): TextAutoSize = TextAutoSize.StepBased(
	minFontSize = smallest.asFixedText(),
	maxFontSize = style.fontSize,
)

/** A small table row: what it is, and the value. With large text the value goes below. */
@Composable
fun FactRow(name: String, value: String, nameWidth: Dp) {
	if (value.isBlank()) {
		return
	}
	val label: @Composable (Modifier) -> Unit = { modifier ->
		Text(
			text = name,
			modifier = modifier,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
	if (LocalDensity.current.fontScale > STACKED_FONT_SCALE) {
		Column {
			label(Modifier)
			Text(value, style = MaterialTheme.typography.labelMedium)
		}
	} else {
		Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			label(Modifier.width(nameWidth))
			Text(value, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
		}
	}
}
