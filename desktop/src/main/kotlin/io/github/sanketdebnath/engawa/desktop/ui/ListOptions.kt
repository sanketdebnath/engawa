package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigContent
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigViewModel
import io.github.sanketdebnath.engawa.list.ui.config.ListLook
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.browse_show_as
import io.github.sanketdebnath.engawa.ui.resources.list_options
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/** What the header above the panel and the margin below it take. */
private val PanelMargins = 128.dp
private val PanelShape = RoundedCornerShape(32.dp)

@Composable
fun ListOptionsButton(options: ListConfigViewModel, state: WindowState) {
	var isOpen by remember { mutableStateOf(false) }
	Box {
		RoundButton(Icons.Tune, stringResource(Res.string.list_options), onClick = { isOpen = true }, isOn = isOpen)
		if (isOpen) {
			ListOptionsPanel(options, state) { isOpen = false }
		}
	}
}

@Composable
private fun ListOptionsPanel(options: ListConfigViewModel, state: WindowState, onDismiss: () -> Unit) {
	LaunchedEffect(options) {
		options.state.drop(1).collect { state.isGrid = it.look != ListLook.DECK }
	}
	SmallPanel(onDismiss, width = 420.dp) {
		Text(
			stringResource(Res.string.browse_show_as),
			Modifier.semantics { heading() },
			style = MaterialTheme.typography.headlineSmall,
		)
		ListConfigContent(options)
	}
}

/** Opens below the button it stands beside. */
@Composable
fun SmallPanel(onDismiss: () -> Unit, width: Dp, content: @Composable ColumnScope.() -> Unit) {
	val density = LocalDensity.current
	val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
	CloseOnEscape(onDismiss)
	Popup(
		alignment = Alignment.TopEnd,
		offset = with(density) { IntOffset(0, 56.dp.roundToPx()) },
		onDismissRequest = onDismiss,
		properties = PopupProperties(focusable = true),
	) {
		Surface(
			Modifier.width(width).border(1.dp, MaterialTheme.colorScheme.outlineVariant, PanelShape),
			shape = PanelShape,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			shadowElevation = 12.dp,
		) {
			Column(
				Modifier
					.heightIn(max = windowHeight - PanelMargins)
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 22.dp, vertical = 20.dp),
				verticalArrangement = Arrangement.spacedBy(20.dp),
				content = content,
			)
		}
	}
}
