package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources._continue
import io.github.sanketdebnath.engawa.ui.resources.ic_play
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Opens the last manga. */
@Composable
fun ContinueButton(onClick: () -> Unit) {
	Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
		HeaderButton(painterResource(Res.drawable.ic_play), stringResource(Res.string._continue), onClick = onClick)
	}
}

/** @param isActive marks a button whose choice is in effect, such as a filter */
@Composable
fun HeaderButton(
	icon: Painter,
	label: String,
	modifier: Modifier = Modifier,
	isActive: Boolean = false,
	onClick: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	IconButton(
		onClick = onClick,
		modifier = modifier
			.size(48.dp)
			.semantics { selected = isActive },
		colors = if (isActive) {
			IconButtonDefaults.iconButtonColors(containerColor = colors.onSurface, contentColor = colors.surface)
		} else {
			IconButtonDefaults.iconButtonColors()
		},
	) {
		Icon(icon, contentDescription = label)
	}
}
