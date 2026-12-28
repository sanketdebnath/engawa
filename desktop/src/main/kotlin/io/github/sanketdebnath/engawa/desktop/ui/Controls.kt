package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.clear
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.search_shortcut
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource

private val ButtonSize = 48.dp

/** @param label appears when the mouse rests on the button, as an icon alone says little */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoundButton(
	icon: ImageVector,
	label: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	isOn: Boolean = false,
	isEnabled: Boolean = true,
) {
	val colors = MaterialTheme.colorScheme
	TooltipArea(
		tooltip = {
			Text(
				label,
				modifier = Modifier
					.background(colors.surfaceContainerHighest, CircleShape)
					.padding(horizontal = 16.dp, vertical = 10.dp),
				color = colors.onSurface,
				style = MaterialTheme.typography.labelMedium,
			)
		},
		modifier = modifier,
	) {
		Box(
			Modifier
				.size(ButtonSize)
				.clip(CircleShape)
				.background(if (isOn) colors.surfaceContainerHighest else Color.Transparent)
				.clickable(enabled = isEnabled, role = Role.Button, onClick = onClick),
			contentAlignment = Alignment.Center,
		) {
			Icon(icon, contentDescription = label, tint = LocalContentColor.current.copy(alpha = if (isEnabled) 1f else 0.38f))
		}
	}
}

/** The next action of a screen, and the only orange thing on it. */
@Composable
fun PrimaryButton(
	label: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	icon: ImageVector? = null,
	isEnabled: Boolean = true,
	shape: Shape = CircleShape,
) {
	val colors = MaterialTheme.colorScheme
	Row(
		modifier
			.height(64.dp)
			.clip(shape)
			.background(if (isEnabled) colors.primary else colors.surfaceContainerHigh)
			.clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
			.padding(horizontal = 24.dp),
		horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
		verticalAlignment = Alignment.CenterVertically,
	) {
		val color = if (isEnabled) colors.onPrimary else colors.onSurfaceVariant
		icon?.let { Icon(it, contentDescription = null, tint = color) }
		Text(label, color = color, style = MaterialTheme.typography.titleMedium, maxLines = 1)
	}
}

/** @param isOn reverses ink and paper, for a choice that has been made */
@Composable
fun TonalButton(
	label: String,
	icon: ImageVector?,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	isOn: Boolean = false,
) {
	val colors = MaterialTheme.colorScheme
	Row(
		modifier
			.height(ButtonSize)
			.clip(CircleShape)
			.background(if (isOn) colors.onSurface else colors.surfaceContainerHighest)
			.clickable(role = Role.Button, onClick = onClick)
			.padding(horizontal = 20.dp),
		horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
		verticalAlignment = Alignment.CenterVertically,
	) {
		val color = if (isOn) colors.surface else colors.onSurface
		icon?.let { Icon(it, contentDescription = null, Modifier.size(20.dp), tint = color) }
		Text(label, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
	}
}

/** Joined buttons of which one is chosen. */
@Composable
fun Segments(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
		labels.forEachIndexed { index, label ->
			val isSelected = index == selected
			val start = if (isSelected || index == 0) 24.dp else 10.dp
			val end = if (isSelected || index == labels.lastIndex) 24.dp else 10.dp
			Box(
				Modifier
					.weight(1f)
					.height(ButtonSize)
					.clip(RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start))
					.background(if (isSelected) colors.onSurface else colors.surfaceContainerHigh)
					.selectable(isSelected, role = Role.Tab) { onSelect(index) },
				contentAlignment = Alignment.Center,
			) {
				Text(
					label,
					color = if (isSelected) colors.surface else colors.onSurface,
					style = MaterialTheme.typography.labelMedium,
				)
			}
		}
	}
}

/** Corners of one row in a joined group. */
fun joinedShape(index: Int, count: Int, outer: Dp = 26.dp, inner: Dp = 10.dp): RoundedCornerShape {
	val top = if (index == 0) outer else inner
	val bottom = if (index == count - 1) outer else inner
	return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * @param requests asks for the keyboard, when the reader presses Ctrl+F
 * @param onSubmit does what the Enter key is for. Null where the search goes along with the typing
 * @param onClose leaves the search with the button that clears it, once there is nothing left to clear
 */
@Composable
fun SearchField(
	query: String,
	placeholder: String,
	requests: Flow<Unit>,
	onQueryChange: (String) -> Unit,
	onFocusChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
	onSubmit: (() -> Unit)? = null,
	onClose: (() -> Unit)? = null,
) {
	val colors = MaterialTheme.colorScheme
	val focus = remember { FocusRequester() }
	var isFocused by remember { mutableStateOf(false) }
	LaunchedEffect(requests) { requests.collect { focus.requestFocus() } }
	BasicTextField(
		value = query,
		onValueChange = onQueryChange,
		modifier = modifier
			.focusRequester(focus)
			.onFocusChanged {
				isFocused = it.isFocused
				onFocusChange(it.isFocused)
			}
			.semantics { contentDescription = placeholder },
		singleLine = true,
		keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
		keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }),
		textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
		cursorBrush = SolidColor(colors.onSurface),
	) { field ->
		val border = if (isFocused) Modifier.border(2.dp, colors.onSurface, CircleShape) else Modifier
		Row(
			Modifier
				.height(ButtonSize)
				.clip(CircleShape)
				.background(colors.surfaceContainerHigh)
				.then(border)
				.padding(start = 18.dp),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(Icons.Search, contentDescription = null, tint = colors.onSurfaceVariant)
			Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
				if (query.isEmpty()) {
					Text(
						placeholder,
						color = colors.onSurfaceVariant,
						style = MaterialTheme.typography.bodyLarge,
						maxLines = 1,
					)
				}
				field()
			}
			when {
				query.isNotEmpty() ->
					RoundButton(Icons.Close, stringResource(Res.string.clear), onClick = { onQueryChange("") })

				onClose != null -> RoundButton(Icons.Close, stringResource(Res.string.close), onClose)
				else -> KeyHint(stringResource(Res.string.search_shortcut), Modifier.padding(end = 12.dp))
			}
		}
	}
}

@Composable
private fun KeyHint(key: String, modifier: Modifier) {
	Box(
		modifier
			.height(26.dp)
			.widthIn(min = 26.dp)
			.background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp))
			.padding(horizontal = 7.dp),
		contentAlignment = Alignment.Center,
	) {
		Text(key, style = MaterialTheme.typography.labelSmall)
	}
}
