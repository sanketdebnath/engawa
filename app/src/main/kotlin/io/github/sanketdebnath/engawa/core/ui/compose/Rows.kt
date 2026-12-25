package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal const val DISABLED_ALPHA = 0.45f

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
	Text(
		text = text,
		modifier = modifier
			.padding(horizontal = 2.dp)
			.semantics { heading() },
		style = MaterialTheme.typography.titleSmall,
	)
}

/** One of several rows joined into a group. Get [corners] from [Corners.column]. */
@Composable
fun ActionRow(
	title: String,
	corners: Corners,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	support: String? = null,
	color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
	leading: (@Composable () -> Unit)? = null,
	trailing: (@Composable RowScope.() -> Unit)? = null,
) {
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = color,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = modifier.fillMaxWidth(),
	) {
		RowContent(title, support, leading, trailing)
	}
}

@Composable
fun SwitchRow(
	title: String,
	isChecked: Boolean,
	corners: Corners,
	onChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
	support: String? = null,
	isEnabled: Boolean = true,
	color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
	val shape = corners.toShape()
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.alpha(if (isEnabled) 1f else DISABLED_ALPHA)
			.clip(shape)
			.toggleable(value = isChecked, enabled = isEnabled, role = Role.Switch, onValueChange = onChange),
		shape = shape,
		color = color,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		RowContent(title, support, leading = null) { InkSwitch(isChecked) }
	}
}

@Composable
private fun RowContent(
	title: String,
	support: String?,
	leading: (@Composable () -> Unit)?,
	trailing: (@Composable RowScope.() -> Unit)?,
) {
	Row(
		modifier = Modifier
			.heightIn(min = 60.dp)
			.padding(horizontal = 16.dp, vertical = 11.dp),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		leading?.invoke()
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(title, style = RowTitleStyle)
			if (!support.isNullOrBlank()) {
				Text(
					text = support,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
		trailing?.invoke(this)
	}
}

/** Ink on paper, because orange is kept for the next action. The row around it handles the taps. */
@Composable
fun InkSwitch(isChecked: Boolean, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	Switch(
		checked = isChecked,
		onCheckedChange = null,
		modifier = modifier,
		colors = SwitchDefaults.colors(
			checkedTrackColor = colors.onSurface,
			checkedThumbColor = colors.surface,
			checkedBorderColor = colors.onSurface,
			uncheckedTrackColor = Color.Transparent,
			uncheckedThumbColor = colors.onSurfaceVariant,
			uncheckedBorderColor = colors.onSurfaceVariant,
		),
	)
}

private const val LARGE_FONT_SCALE = 1.3f

/**
 * A row of joined choices of equal width. With [iconOf] each one also gets an icon above its name.
 * With large letters equal widths would break words, so the choices wrap instead.
 */
@Composable
fun <T> SegmentedRow(
	items: List<T>,
	isSelected: (T) -> Boolean,
	nameOf: @Composable (T) -> String,
	onClick: (T) -> Unit,
	modifier: Modifier = Modifier,
	iconOf: ((T) -> Int)? = null,
) {
	if (LocalDensity.current.fontScale > LARGE_FONT_SCALE) {
		FlowRow(
			modifier = modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			items.forEach { item ->
				ChoiceChip(nameOf(item), isSelected(item), onClick = { onClick(item) }, icon = iconOf?.invoke(item) ?: 0)
			}
		}
		return
	}
	// A name on two lines makes its choice taller, so the others follow
	Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
		items.forEachIndexed { index, item ->
			Choice(
				title = nameOf(item),
				isSelected = isSelected(item),
				corners = Corners.row(index, items.size, 24.dp),
				onClick = { onClick(item) },
				modifier = Modifier.weight(1f).fillMaxHeight(),
				icon = iconOf?.invoke(item) ?: 0,
				minHeight = if (iconOf == null) 48.dp else 72.dp,
			)
		}
	}
}

/**
 * A choice that can stand among others in a wrapping row.
 *
 * @param isSelected null for a link or an action, which has no selection to announce
 */
@Composable
fun ChoiceChip(
	title: String,
	isSelected: Boolean?,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@DrawableRes icon: Int = 0,
) = Choice(
	title = title,
	isSelected = isSelected,
	corners = Corners(16.dp),
	onClick = onClick,
	modifier = modifier,
	chipIcon = icon,
	horizontalPadding = 18.dp,
)

@Composable
private fun Choice(
	title: String,
	isSelected: Boolean?,
	corners: Corners,
	onClick: () -> Unit,
	modifier: Modifier,
	@DrawableRes icon: Int = 0,
	@DrawableRes chipIcon: Int = 0,
	minHeight: Dp = 48.dp,
	horizontalPadding: Dp = 6.dp,
) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = if (isSelected == true) Corners(24.dp) else corners,
		color = if (isSelected == true) colors.onSurface else colors.surfaceContainerHigh,
		contentColor = if (isSelected == true) colors.surface else colors.onSurface,
		modifier = if (isSelected == null) modifier else modifier.semantics { selected = isSelected },
	) {
		Column(
			modifier = Modifier
				.heightIn(min = minHeight)
				.padding(horizontal = horizontalPadding, vertical = 6.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
		) {
			if (icon != 0) {
				Icon(painterResource(icon), contentDescription = null)
			}
			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				if (chipIcon != 0) {
					Icon(painterResource(chipIcon), contentDescription = null, Modifier.size(20.dp))
				}
				Text(
					text = title,
					style = if (icon != 0) {
						MaterialTheme.typography.labelMedium
					} else {
						MaterialTheme.typography.labelLarge
					},
					textAlign = TextAlign.Center,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}

/** The one orange action of a screen or sheet. */
@Composable
fun PrimaryButton(
	title: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@DrawableRes icon: Int = 0,
	isEnabled: Boolean = true,
) = WideButton(title, onClick, modifier, icon, isEnabled, MaterialTheme.colorScheme.primary, 64.dp)

@Composable
fun TonalButton(
	title: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@DrawableRes icon: Int = 0,
	isEnabled: Boolean = true,
) = WideButton(title, onClick, modifier, icon, isEnabled, MaterialTheme.colorScheme.secondaryContainer, 56.dp)

@Composable
private fun WideButton(
	title: String,
	onClick: () -> Unit,
	modifier: Modifier,
	@DrawableRes icon: Int,
	isEnabled: Boolean,
	color: Color,
	height: Dp,
) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = Corners(height / 2),
		// Faded orange with faded text on it could not be read
		color = if (isEnabled) color else colors.surfaceContainerHigh,
		contentColor = if (isEnabled) contentColorFor(color) else colors.onSurfaceVariant,
		isEnabled = isEnabled,
		modifier = modifier.heightIn(min = height),
	) {
		Row(
			modifier = Modifier
				.heightIn(min = height)
				.padding(horizontal = 20.dp),
			horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (icon != 0) {
				Icon(painterResource(icon), contentDescription = null)
			}
			Text(
				text = title,
				autoSize = keepWordsWhole(MaterialTheme.typography.titleMedium),
				style = MaterialTheme.typography.titleMedium,
				textAlign = TextAlign.Center,
			)
		}
	}
}

/** A square shortcut with its icon above its name, for grids of actions in a sheet. */
@Composable
fun ActionTile(
	title: String,
	@DrawableRes icon: Int,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	isSelected: Boolean = false,
) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = Corners(28.dp),
		color = if (isSelected) colors.onSurface else colors.surfaceContainerHigh,
		contentColor = if (isSelected) colors.surface else colors.onSurface,
		modifier = modifier.semantics { selected = isSelected },
	) {
		Column(
			modifier = Modifier
				.heightIn(min = 104.dp)
				.padding(horizontal = 6.dp, vertical = 10.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
		) {
			Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp))
			Text(
				text = title,
				autoSize = shrinkToFit(MaterialTheme.typography.labelMedium),
				style = MaterialTheme.typography.labelMedium,
				textAlign = TextAlign.Center,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}
