package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource

// The shared components with icons of the Android app, for screens that have not moved to :ui yet. 0 means no icon.

@Composable
private fun painterOf(@DrawableRes icon: Int): Painter? = if (icon == 0) null else painterResource(icon)

@Composable
fun PrimaryButton(
	title: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@DrawableRes icon: Int,
	isEnabled: Boolean = true,
) = PrimaryButton(title, onClick, modifier, painterOf(icon), isEnabled)

@Composable
fun TonalButton(
	title: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@DrawableRes icon: Int,
	isEnabled: Boolean = true,
) = TonalButton(title, onClick, modifier, painterOf(icon), isEnabled)

@Composable
fun ChoiceChip(
	title: String,
	isSelected: Boolean?,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@DrawableRes icon: Int,
) = ChoiceChip(title, isSelected, onClick, modifier, painterOf(icon))

@Composable
fun ActionTile(
	title: String,
	@DrawableRes icon: Int,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	isSelected: Boolean = false,
) = ActionTile(title, painterResource(icon), onClick, modifier, isSelected)

@Composable
fun DeckActionRow(
	label: String,
	onClick: () -> Unit,
	@DrawableRes icon: Int = 0,
	@DrawableRes turnIcon: Int,
	turnLabel: String = "",
	onTurn: (() -> Unit)? = null,
	isEnabled: Boolean = true,
) = DeckActionRow(label, onClick, painterOf(icon), painterOf(turnIcon), turnLabel, onTurn, isEnabled)

@Composable
fun DeckActionRow(
	label: String,
	onClick: () -> Unit,
	@DrawableRes icon: Int,
	isEnabled: Boolean = true,
) = DeckActionRow(label, onClick, painterOf(icon), isEnabled = isEnabled)
