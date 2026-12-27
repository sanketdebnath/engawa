package io.github.sanketdebnath.engawa.library.ui

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

// The shared components with icons of the Android app, for screens that have not moved to :ui yet

@Composable
fun HeaderButton(
	@DrawableRes icon: Int,
	label: String,
	modifier: Modifier = Modifier,
	isActive: Boolean = false,
	onClick: () -> Unit,
) = HeaderButton(painterResource(icon), label, modifier, isActive, onClick)

@Composable
internal fun OutlinedDeck(
	@DrawableRes icon: Int,
	title: String,
	text: String,
	action: String?,
	onAction: () -> Unit,
	modifier: Modifier,
) = OutlinedDeck(painterResource(icon), title, text, action, onAction, modifier)
