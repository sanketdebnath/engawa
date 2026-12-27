package io.github.sanketdebnath.engawa.settings.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** Narrower columns would cut the names in a row of four choices. */
private val MinWidthForTwo = 680.dp
private val ColumnGap = 24.dp
private val BlockGap = 22.dp

/** Where the second column begins. Kept, so that a block that opens or grows does not move to the other column. */
private class Split(var blockCount: Int = -1, var index: Int = 0)

/** The blocks of a page below each other, on a wide page in two columns of about the same height. */
@Composable
internal fun SettingsColumns(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
	val split = remember { Split() }
	Layout(content, modifier) { measurables, constraints ->
		val isWide = constraints.maxWidth >= MinWidthForTwo.roundToPx()
		val columnGap = ColumnGap.roundToPx()
		val blockGap = BlockGap.roundToPx()
		val columnWidth = if (isWide) (constraints.maxWidth - columnGap) / 2 else constraints.maxWidth
		val blocks = measurables.map {
			it.measure(constraints.copy(minWidth = 0, maxWidth = columnWidth, minHeight = 0))
		}
		if (split.blockCount != blocks.size) {
			split.blockCount = blocks.size
			split.index = secondColumnStart(blocks.map { it.height }, blockGap)
		}
		val columns = if (isWide) {
			listOf(blocks.take(split.index), blocks.drop(split.index))
		} else {
			listOf(blocks)
		}
		val height = columns.maxOf { column -> columnHeight(column.map { it.height }, blockGap) }
		// A page shorter than the window would otherwise be moved to the middle of it
		layout(constraints.maxWidth, constraints.constrainHeight(height)) {
			columns.forEachIndexed { index, column ->
				var y = 0
				column.forEach { block ->
					block.placeRelative(index * (columnWidth + columnGap), y)
					y += block.height + blockGap
				}
			}
		}
	}
}

/** Keeps a group and the note about it in one column. */
@Composable
internal fun KeepTogether(content: @Composable () -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(BlockGap)) { content() }
}

/** The index of the block that starts the second column, so that the taller of both is as short as possible. */
internal fun secondColumnStart(heights: List<Int>, gap: Int): Int = (0..heights.size)
	.reversed()
	.minBy { max(columnHeight(heights.take(it), gap), columnHeight(heights.drop(it), gap)) }

private fun columnHeight(heights: List<Int>, gap: Int): Int =
	if (heights.isEmpty()) 0 else heights.sum() + gap * (heights.size - 1)
