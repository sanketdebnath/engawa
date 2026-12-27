package io.github.sanketdebnath.engawa.explore.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.SourceSettings
import io.github.sanketdebnath.engawa.core.ui.compose.CardTab
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FactRow
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.util.ext.calculateTimeAgo
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import java.time.Instant

/** Sign-in state of a source. [canSignIn] is false for sites without accounts. */
data class SourceAccount(
	val canSignIn: Boolean,
	val username: String?,
)

interface SourceCardListener {

	fun onPinClick(card: SourceCard)

	fun onRandomClick(card: SourceCard)

	fun onWebsiteClick(card: SourceCard)

	fun onSignInClick(card: SourceCard)

	fun onClearCookiesClick(card: SourceCard)

	fun onShortcutClick(card: SourceCard)

	fun onMoreSettingsClick(card: SourceCard)

	fun onRemoveClick(card: SourceCard)
}

@Composable
fun SourceCardBack(card: SourceCard, account: SourceAccount?, listener: SourceCardListener) {
	var isOptions by rememberSaveable { mutableStateOf(false) }
	Column(Modifier.fillMaxSize()) {
		Row(
			modifier = Modifier.padding(10.dp),
			horizontalArrangement = Arrangement.spacedBy(3.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			CardTab(stringResource(R.string.about), 0, !isOptions, Modifier.weight(1f)) { isOptions = false }
			CardTab(stringResource(R.string.options), 1, isOptions, Modifier.weight(1f)) { isOptions = true }
			PinButton(card, listener)
		}
		val scroll = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
		if (isOptions) {
			SourceOptions(card, account, listener, scroll.padding(start = 10.dp, end = 10.dp, bottom = 14.dp))
		} else {
			SourceFacts(
				card = card,
				account = account,
				listener = listener,
				modifier = scroll.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp),
			)
		}
	}
}

@Composable
internal fun PinButton(card: SourceCard, listener: SourceCardListener) {
	IconButton(onClick = { listener.onPinClick(card) }, modifier = Modifier.size(48.dp)) {
		val isPinned = card.source.isPinned
		Icon(
			painter = painterResource(if (isPinned) R.drawable.ic_unpin else R.drawable.ic_pin),
			contentDescription = stringResource(if (isPinned) R.string.source_unpin else R.string.source_pin),
		)
	}
}

@Composable
internal fun SourceFacts(
	card: SourceCard,
	account: SourceAccount?,
	listener: SourceCardListener,
	modifier: Modifier = Modifier,
) {
	Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
		Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
			Fact(stringResource(R.string.language), card.source.languageName())
			Fact(stringResource(R.string.source_your_manga), libraryText(card))
			Fact(stringResource(R.string.source_last_used), lastUsedText(card))
			Fact(
				stringResource(R.string.sign_in),
				when {
					account == null -> stringResource(R.string.loading_)
					!account.canSignIn -> stringResource(R.string.source_sign_in_not_needed)
					account.username != null -> account.username
					else -> stringResource(R.string.source_sign_in_optional)
				},
			)
		}
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			AboutAction(R.drawable.ic_dice, stringResource(R.string.source_random), 0) { listener.onRandomClick(card) }
			AboutAction(R.drawable.ic_web, stringResource(R.string.source_website), 1) { listener.onWebsiteClick(card) }
		}
	}
}

@Composable
fun libraryText(card: SourceCard): String = if (card.libraryCount > 0) {
	pluralStringResource(R.plurals.source_in_library, card.libraryCount, card.libraryCount)
} else {
	stringResource(R.string.source_none_yet)
}

@Composable
fun lastUsedText(card: SourceCard): String {
	val context = LocalContext.current
	return card.lastUsedAt.takeIf { it > 0L }
		?.let { calculateTimeAgo(Instant.ofEpochMilli(it), showMonths = true) }
		?.format(context)
		?: stringResource(R.string.never)
}

@Composable
private fun Fact(name: String, value: String) = FactRow(name, value, nameWidth = 78.dp)

@Composable
private fun AboutAction(@DrawableRes icon: Int, title: String, index: Int, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners.column(index, 2, 22.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 52.dp),
	) {
		Row(
			modifier = Modifier.padding(horizontal = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(painterResource(icon), contentDescription = null)
			Text(title, style = MaterialTheme.typography.labelLarge)
		}
	}
}

@Composable
internal fun SourceOptions(
	card: SourceCard,
	account: SourceAccount?,
	listener: SourceCardListener,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val sourceSettings = remember(card.source.name) { SourceSettings(context, card.source) }
	var isSlow by remember(sourceSettings) { mutableStateOf(sourceSettings.isSlowdownEnabled) }
	var isAlertOn by remember(sourceSettings) { mutableStateOf(!sourceSettings.isCaptchaNotificationsDisabled) }
	// "More settings" has the same two switches
	LifecycleResumeEffect(sourceSettings) {
		isSlow = sourceSettings.isSlowdownEnabled
		isAlertOn = !sourceSettings.isCaptchaNotificationsDisabled
		onPauseOrDispose { }
	}
	Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
		OptionSwitch(
			title = stringResource(R.string.source_slow),
			support = stringResource(R.string.source_slow_hint),
			isChecked = isSlow,
		) {
			isSlow = it
			sourceSettings.isSlowdownEnabled = it
		}
		OptionSwitch(
			title = stringResource(R.string.source_check_alerts),
			support = stringResource(R.string.source_check_alerts_hint),
			isChecked = isAlertOn,
		) {
			isAlertOn = it
			sourceSettings.isCaptchaNotificationsDisabled = !it
		}
		if (account?.canSignIn == true && account.username == null) {
			Option(stringResource(R.string.sign_in), R.drawable.ic_chevron_right) { listener.onSignInClick(card) }
		}
		Option(stringResource(R.string.clear_cookies)) { listener.onClearCookiesClick(card) }
		Option(stringResource(R.string.create_shortcut)) { listener.onShortcutClick(card) }
		Option(stringResource(R.string.source_more_settings)) { listener.onMoreSettingsClick(card) }
		if (card.canRemove) {
			Option(stringResource(R.string.source_remove)) { listener.onRemoveClick(card) }
		}
	}
}

@Composable
private fun OptionSwitch(title: String, support: String, isChecked: Boolean, onChange: (Boolean) -> Unit) {
	val colors = MaterialTheme.colorScheme
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.clip(OptionShape)
			.toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange),
		shape = OptionShape,
		color = colors.surfaceContainerHigh,
		contentColor = colors.onSurface,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 56.dp)
				.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Column(Modifier.weight(1f)) {
				Text(title, style = MaterialTheme.typography.labelLarge)
				Text(support, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
			}
			// Ink on paper: orange is kept for the next action
			Switch(
				checked = isChecked,
				onCheckedChange = null,
				colors = SwitchDefaults.colors(
					checkedTrackColor = colors.onSurface,
					checkedThumbColor = colors.surface,
					checkedBorderColor = colors.onSurface,
					uncheckedTrackColor = colors.surfaceContainerHigh,
					uncheckedThumbColor = colors.onSurfaceVariant,
					uncheckedBorderColor = colors.onSurfaceVariant,
				),
			)
		}
	}
}

private val OptionShape = RoundedCornerShape(14.dp)

@Composable
private fun Option(title: String, @DrawableRes trailingIcon: Int = 0, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(14.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 52.dp),
	) {
		Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
			Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
			if (trailingIcon != 0) {
				Icon(painterResource(trailingIcon), contentDescription = null)
			}
		}
	}
}
