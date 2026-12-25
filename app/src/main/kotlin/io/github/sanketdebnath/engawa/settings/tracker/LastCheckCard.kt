package io.github.sanketdebnath.engawa.settings.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.InkSwitch
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.settings.compose.CoverRow
import io.github.sanketdebnath.engawa.settings.compose.formatDayAndTime
import io.github.sanketdebnath.engawa.tracker.domain.LastCheck

/** What the last check found, with the switch for all checks. */
@Composable
internal fun LastCheckCard(
	lastCheck: LastCheck?,
	isEnabled: Boolean,
	isChecking: Boolean,
	onEnabledChange: (Boolean) -> Unit,
	onCheckClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val colors = MaterialTheme.colorScheme
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(32.dp),
		color = colors.surfaceContainerLow,
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			val title = title(lastCheck, isEnabled)
			// The heading alone does not say what the switch is for
			val switchLabel = stringResource(R.string.check_new_chapters_title) + ". " + title
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(min = 48.dp)
					.toggleable(value = isEnabled, role = Role.Switch, onValueChange = onEnabledChange)
					.semantics { contentDescription = switchLabel },
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					// Smaller than a screen title, so that a time with AM or PM fits beside the switch
					Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp))
					if (lastCheck?.time != null) {
						Text(
							text = summary(lastCheck),
							style = MaterialTheme.typography.bodyMedium,
							color = colors.onSurfaceVariant,
						)
					}
				}
				InkSwitch(isEnabled)
			}
			val manga = lastCheck?.manga.orEmpty()
			if (manga.isNotEmpty()) {
				CoverRow(manga, coverWidth = 56.dp, ground = colors.surfaceContainerLow)
			}
			TonalButton(
				title = stringResource(if (isChecking) R.string.checking else R.string.check_now),
				onClick = onCheckClick,
				modifier = Modifier.fillMaxWidth(),
				icon = R.drawable.ic_refresh,
				isEnabled = isEnabled && !isChecking,
			)
		}
	}
}

@Composable
private fun title(lastCheck: LastCheck?, isEnabled: Boolean): String = when {
	!isEnabled -> stringResource(R.string.checks_are_off)
	lastCheck == null -> stringResource(R.string.computing_)
	else -> lastCheck.time?.let {
		stringResource(R.string.checked_at, LocalContext.current.formatDayAndTime(it))
	} ?: stringResource(R.string.not_checked_yet)
}

@Composable
private fun summary(lastCheck: LastCheck): String {
	val checked = pluralStringResource(R.plurals.manga_checked, lastCheck.checkedCount, lastCheck.checkedCount)
	val found = if (lastCheck.newChapters > 0) {
		pluralStringResource(R.plurals.new_chapters, lastCheck.newChapters, lastCheck.newChapters)
	} else {
		stringResource(R.string.nothing_new).replaceFirstChar { it.lowercase() }
	}
	return "$checked, $found"
}
