package org.koitharu.kotatsu.settings.appearance

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.Fragment
import org.koitharu.kotatsu.core.ui.compose.Corners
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

/** Opens a page one level below the current one. */
fun Fragment.openSettingsSubPage(fragmentClass: Class<out Fragment>) {
	(requireActivity() as SettingsActivity).openFragment(fragmentClass, args = null, isFromRoot = false)
}
