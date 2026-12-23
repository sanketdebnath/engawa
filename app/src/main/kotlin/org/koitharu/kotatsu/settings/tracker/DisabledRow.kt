package org.koitharu.kotatsu.settings.tracker

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.DISABLED_ALPHA

/** Stands in for a setting that another setting has switched off, because the setting rows cannot be disabled. */
@Composable
internal fun DisabledRow(title: String, support: String?, corners: Corners, modifier: Modifier = Modifier) {
	ActionRow(
		title = title,
		corners = corners,
		onClick = {},
		modifier = modifier
			.alpha(DISABLED_ALPHA)
			.semantics { disabled() },
		support = support,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
}
