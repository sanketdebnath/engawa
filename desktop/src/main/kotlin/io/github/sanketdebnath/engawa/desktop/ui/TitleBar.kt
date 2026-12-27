package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.maximise
import io.github.sanketdebnath.engawa.desktop.resources.minimise
import io.github.sanketdebnath.engawa.desktop.resources.restore
import org.jetbrains.compose.resources.stringResource

private val CloseRed = Color(0xFFC42B1C)

/** @param dragArea moves the window. Only the window itself knows how. */
@Composable
fun TitleBar(
	title: String,
	isMaximised: Boolean,
	onMinimise: () -> Unit,
	onMaximise: () -> Unit,
	onClose: () -> Unit,
	dragArea: @Composable (Modifier, @Composable () -> Unit) -> Unit,
) {
	Row(Modifier.fillMaxWidth().height(TitleBarHeight)) {
		dragArea(Modifier.weight(1f)) {
			Box(Modifier.fillMaxSize().padding(start = 20.dp), contentAlignment = Alignment.CenterStart) {
				Text(
					title,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					style = MaterialTheme.typography.labelSmall,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
		CaptionButton(stringResource(Res.string.minimise), onMinimise) { color ->
			drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
		}
		CaptionButton(stringResource(if (isMaximised) Res.string.restore else Res.string.maximise), onMaximise) { color ->
			val line = Stroke(1.dp.toPx())
			if (isMaximised) {
				val gap = 2.dp.toPx()
				val sheet = Size(size.width - gap, size.height - gap)
				drawRect(color, Offset(0f, gap), sheet, style = line)
				drawLine(color, Offset(gap, 0f), Offset(size.width, 0f), line.width)
				drawLine(color, Offset(size.width, 0f), Offset(size.width, size.height - gap), line.width)
			} else {
				drawRect(color, style = line)
			}
		}
		CaptionButton(stringResource(Res.string.close), onClose, hoverColor = CloseRed) { color ->
			drawLine(color, Offset.Zero, Offset(size.width, size.height), 1.dp.toPx())
			drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), 1.dp.toPx())
		}
	}
}

@Composable
private fun CaptionButton(
	label: String,
	onClick: () -> Unit,
	hoverColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
	draw: DrawScope.(Color) -> Unit,
) {
	val interactions = remember { MutableInteractionSource() }
	val isHovered by interactions.collectIsHoveredAsState()
	val color = if (isHovered && hoverColor == CloseRed) Color.White else MaterialTheme.colorScheme.onSurface
	Box(
		Modifier
			.size(46.dp, TitleBarHeight)
			.hoverable(interactions)
			.background(if (isHovered) hoverColor else Color.Transparent)
			.clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
			.semantics { contentDescription = label },
		contentAlignment = Alignment.Center,
	) {
		Canvas(Modifier.size(10.dp)) { draw(color) }
	}
}
