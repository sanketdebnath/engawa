package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.BreakIterator

/** From here on a label and its value no longer fit side by side. */
private const val STACKED_FONT_SCALE = 1.3f
private const val FONT_STEP = 1f

/** A size that does not follow the text size of the phone, for letters that are part of a picture. */
@Composable
fun Dp.asFixedText(): TextUnit = with(LocalDensity.current) { this@asFixedText.toSp() }

/**
 * Lets text shrink before it is cut or a word is split, but not below [smallest], which large text settings do not
 * lower either.
 */
@Composable
fun shrinkToFit(style: TextStyle, smallest: Dp = 12.dp): TextAutoSize =
	WholeWords(smallest = smallest.asFixedText(), largest = style.fontSize, mayBeCut = false)

/** For titles of any length side by side: long ones are cut at the usual size, only a split word makes text smaller. */
@Composable
fun keepWordsWhole(style: TextStyle): TextAutoSize =
	WholeWords(smallest = 12.dp.asFixedText(), largest = style.fontSize, mayBeCut = true)

/** [TextAutoSize.StepBased] takes a word that is split over two lines for text that fits. */
private data class WholeWords(
	private val smallest: TextUnit,
	private val largest: TextUnit,
	private val mayBeCut: Boolean,
) : TextAutoSize {

	override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
		val lineBreaks = BreakIterator.getLineInstance().apply { setText(text.text) }
		return generateSequence(largest.value) { it - FONT_STEP }
			.takeWhile { it > smallest.value }
			.map { it.sp }
			.firstOrNull { size -> performLayout(constraints, text, size).isWhole(lineBreaks) }
			// With a small text size on the phone, the floor can lie above the usual size. A word that is split at every
			// size gains nothing from being small as well.
			?: if (mayBeCut) largest else minOf(smallest.value, largest.value).sp
	}

	private fun TextLayoutResult.isWhole(lineBreaks: BreakIterator): Boolean =
		(mayBeCut || (!hasVisualOverflow && !isLineEllipsized(lineCount - 1))) &&
			(0 until lineCount - 1).all { line -> lineBreaks.isBoundary(getLineEnd(line)) }
}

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
