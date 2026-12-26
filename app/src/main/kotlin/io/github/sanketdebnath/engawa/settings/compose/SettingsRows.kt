package io.github.sanketdebnath.engawa.settings.compose

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.RowTitleStyle
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.library.ui.InkSlider

/** The key of the setting that the search in settings led to. */
val LocalFocusedSetting = staticCompositionLocalOf<String?> { null }

/** Every row names its setting with this, so that the search can scroll to it and mark it. */
@Composable
fun Modifier.setting(key: String): Modifier {
	if (LocalFocusedSetting.current != key) {
		return this
	}
	val requester = remember { BringIntoViewRequester() }
	LaunchedEffect(requester) { requester.bringIntoView() }
	return bringIntoViewRequester(requester)
		.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(26.dp))
}

class SettingsGroupScope internal constructor() {

	internal val rows = ArrayList<@Composable (Corners) -> Unit>()

	/** Leave a row out by not calling this, so that the corners of the others stay right. */
	fun row(content: @Composable (Corners) -> Unit) {
		rows += content
	}
}

/** Joined rows under one title. */
@Composable
fun SettingsGroup(title: String?, modifier: Modifier = Modifier, content: SettingsGroupScope.() -> Unit) {
	val rows = SettingsGroupScope().apply(content).rows
	Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
		if (title != null) {
			SectionTitle(title, Modifier.padding(bottom = 7.dp))
		}
		rows.forEachIndexed { index, row -> row(Corners.column(index, rows.size, 26.dp)) }
	}
}

/**
 * Opens another page or screen.
 *
 * @param isOpen whether that page is already shown beside this row
 */
@Composable
fun LinkRow(
	title: String,
	corners: Corners,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	support: String? = null,
	icon: Int = 0,
	isOpen: Boolean = false,
) = ActionRow(
	title = title,
	corners = corners,
	onClick = onClick,
	modifier = if (isOpen) modifier.semantics { selected = true } else modifier,
	support = support,
	color = with(MaterialTheme.colorScheme) { if (isOpen) secondaryContainer else surfaceContainerLow },
	leading = if (icon != 0) {
		{ Icon(painterResource(icon), contentDescription = null) }
	} else {
		null
	},
	trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
)

/** Shows the current choice and opens a dialog with all of them. Use a SegmentedRow for two to four short ones. */
@Composable
fun <T> ChoiceRow(
	title: String,
	items: List<T>,
	selected: T?,
	nameOf: @Composable (T) -> String,
	corners: Corners,
	onSelect: (T) -> Unit,
	modifier: Modifier = Modifier,
	support: String? = selected?.let { nameOf(it) },
) {
	var isOpen by rememberSaveable { mutableStateOf(false) }
	ActionRow(
		title = title,
		corners = corners,
		onClick = { isOpen = true },
		modifier = modifier,
		support = support,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		trailing = { Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null) },
	)
	if (isOpen) {
		SettingsDialog(title, onDismiss = { isOpen = false }) {
			DialogChoices(items, isSelected = { it == selected }, nameOf) {
				isOpen = false
				onSelect(it)
			}
		}
	}
}

/** Like [ChoiceRow], for any number of choices at once. */
@Composable
fun <T> MultiChoiceRow(
	title: String,
	items: List<T>,
	selected: Set<T>,
	nameOf: @Composable (T) -> String,
	corners: Corners,
	onChange: (Set<T>) -> Unit,
	modifier: Modifier = Modifier,
	support: String? = null,
) {
	var isOpen by rememberSaveable { mutableStateOf(false) }
	val names = items.filter { it in selected }.map { nameOf(it) }
	ActionRow(
		title = title,
		corners = corners,
		onClick = { isOpen = true },
		modifier = modifier,
		support = support ?: names.joinToString().ifEmpty { stringResource(R.string.none) },
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		trailing = { Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null) },
	)
	if (isOpen) {
		SettingsDialog(title, onDismiss = { isOpen = false }) {
			DialogChoices(items, isSelected = { it in selected }, nameOf) {
				onChange(if (it in selected) selected - it else selected + it)
			}
		}
	}
}

/** @param validate the problem with a text, or null when it can be saved */
@Composable
fun TextRow(
	title: String,
	value: String,
	corners: Corners,
	onSave: (String) -> Unit,
	modifier: Modifier = Modifier,
	support: String? = value,
	hint: String? = null,
	keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
	visualTransformation: VisualTransformation = VisualTransformation.None,
	validate: (String) -> String? = { null },
) {
	var isOpen by rememberSaveable { mutableStateOf(false) }
	ActionRow(
		title = title,
		corners = corners,
		onClick = { isOpen = true },
		modifier = modifier,
		support = support,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
	if (!isOpen) {
		return
	}
	// Not saveable on purpose: it can be a password, which must not reach the saved state
	var text by remember { mutableStateOf(value) }
	val problem = validate(text)
	EngawaDialog(
		title = title,
		onDismiss = { isOpen = false },
		buttons = {
			DialogButton(stringResource(android.R.string.cancel), onClick = { isOpen = false })
			DialogButton(
				title = stringResource(R.string.save),
				onClick = {
					isOpen = false
					onSave(text.trim())
				},
				isPrimary = true,
				isEnabled = problem == null,
			)
		},
	) {
		DialogTextField(
			value = text,
			onValueChange = { text = it },
			placeholder = hint,
			problem = problem,
			keyboardOptions = keyboardOptions,
			visualTransformation = visualTransformation,
		)
	}
}

@Composable
internal fun DialogTextField(
	value: String,
	onValueChange: (String) -> Unit,
	placeholder: String?,
	problem: String?,
	keyboardOptions: KeyboardOptions,
	visualTransformation: VisualTransformation = VisualTransformation.None,
) = TextField(
	value = value,
	onValueChange = onValueChange,
	modifier = Modifier.fillMaxWidth(),
	placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
	supportingText = problem?.let { { Text(it) } },
	isError = problem != null,
	singleLine = true,
	keyboardOptions = keyboardOptions,
	visualTransformation = visualTransformation,
	shape = RoundedCornerShape(18.dp),
	colors = TextFieldDefaults.colors(
		focusedIndicatorColor = Color.Transparent,
		unfocusedIndicatorColor = Color.Transparent,
		errorIndicatorColor = Color.Transparent,
		cursorColor = MaterialTheme.colorScheme.onSurface,
	),
)

/** Saves once the finger is lifted. */
@Composable
fun SliderSettingRow(
	title: String,
	value: Float,
	range: ClosedFloatingPointRange<Float>,
	valueText: @Composable (Float) -> String,
	corners: Corners,
	onSave: (Float) -> Unit,
	modifier: Modifier = Modifier,
	steps: Int = 0,
) {
	var current by remember(value) { mutableStateOf(value) }
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = corners.toShape(),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
			Text(title, style = RowTitleStyle)
			InkSlider(
				value = current,
				range = range,
				label = title,
				valueText = valueText(current),
				onChange = { current = it },
				steps = steps,
				onChangeFinished = { onSave(current) },
			)
		}
	}
}

@Composable
private fun SettingsDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
	EngawaDialog(
		title = title,
		onDismiss = onDismiss,
		buttons = { DialogButton(stringResource(R.string.close), onClick = onDismiss) },
		content = content,
	)
}

@Composable
private fun <T> DialogChoices(
	items: List<T>,
	isSelected: (T) -> Boolean,
	nameOf: @Composable (T) -> String,
	onClick: (T) -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
		items.forEachIndexed { index, item ->
			val isItemSelected = isSelected(item)
			PressableSurface(
				onClick = { onClick(item) },
				corners = Corners.column(index, items.size, 24.dp),
				color = if (isItemSelected) colors.onSurface else colors.surfaceContainerHigh,
				contentColor = if (isItemSelected) colors.surface else colors.onSurface,
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(min = 48.dp)
					.semantics {
						selected = isItemSelected
						role = Role.RadioButton
					},
			) {
				Text(
					text = nameOf(item),
					modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
					style = MaterialTheme.typography.labelLarge,
				)
			}
		}
	}
}
