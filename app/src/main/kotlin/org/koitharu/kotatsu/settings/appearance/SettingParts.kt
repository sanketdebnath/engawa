package org.koitharu.kotatsu.settings.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.DISABLED_ALPHA
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.settings.SettingsActivity
import org.koitharu.kotatsu.settings.compose.setting

/** A switch for the setting [key], in the colour of the other settings rows. */
@Composable
fun SettingSwitch(
	key: String,
	title: String,
	isChecked: Boolean,
	corners: Corners,
	onChange: (Boolean) -> Unit,
	support: String? = null,
	isEnabled: Boolean = true,
) = SwitchRow(
	title = title,
	isChecked = isChecked,
	corners = corners,
	onChange = onChange,
	modifier = Modifier.setting(key),
	support = support,
	isEnabled = isEnabled,
	color = MaterialTheme.colorScheme.surfaceContainerLow,
)

/** Stands for a row that another setting has turned off, for the rows that cannot be disabled. */
@Composable
fun DisabledRow(key: String, title: String, value: String, corners: Corners) {
	Surface(
		modifier = Modifier
			.setting(key)
			.fillMaxWidth()
			.alpha(DISABLED_ALPHA)
			.semantics(mergeDescendants = true) { disabled() },
		shape = corners.toShape(),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(horizontal = 16.dp, vertical = 11.dp),
			verticalArrangement = Arrangement.spacedBy(2.dp),
		) {
			Text(title, style = MaterialTheme.typography.titleSmall)
			Text(value, style = MaterialTheme.typography.bodyMedium)
		}
	}
}

/** Opens a page one level below the current one. */
fun Fragment.openSettingsSubPage(fragmentClass: Class<out Fragment>) {
	(requireActivity() as SettingsActivity).openFragment(fragmentClass, args = null, isFromRoot = false)
}
