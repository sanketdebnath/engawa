package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.prefs.SourceSettings
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FactRow
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.util.ext.calculateTimeAgo
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.clear_cookies
import io.github.sanketdebnath.engawa.ui.resources.ic_chevron_right
import io.github.sanketdebnath.engawa.ui.resources.ic_dice
import io.github.sanketdebnath.engawa.ui.resources.ic_pin
import io.github.sanketdebnath.engawa.ui.resources.ic_unpin
import io.github.sanketdebnath.engawa.ui.resources.ic_web
import io.github.sanketdebnath.engawa.ui.resources.language
import io.github.sanketdebnath.engawa.ui.resources.loading_
import io.github.sanketdebnath.engawa.ui.resources.never
import io.github.sanketdebnath.engawa.ui.resources.sign_in
import io.github.sanketdebnath.engawa.ui.resources.source_check_alerts
import io.github.sanketdebnath.engawa.ui.resources.source_check_alerts_hint
import io.github.sanketdebnath.engawa.ui.resources.source_in_library
import io.github.sanketdebnath.engawa.ui.resources.source_last_used
import io.github.sanketdebnath.engawa.ui.resources.source_none_yet
import io.github.sanketdebnath.engawa.ui.resources.source_pin
import io.github.sanketdebnath.engawa.ui.resources.source_random
import io.github.sanketdebnath.engawa.ui.resources.source_remove
import io.github.sanketdebnath.engawa.ui.resources.source_sign_in_not_needed
import io.github.sanketdebnath.engawa.ui.resources.source_sign_in_optional
import io.github.sanketdebnath.engawa.ui.resources.source_slow
import io.github.sanketdebnath.engawa.ui.resources.source_slow_hint
import io.github.sanketdebnath.engawa.ui.resources.source_unpin
import io.github.sanketdebnath.engawa.ui.resources.source_website
import io.github.sanketdebnath.engawa.ui.resources.source_your_manga
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.time.Instant

/** Sign-in state of a source. [canSignIn] is false for sites without accounts. */
data class SourceAccount(
	val canSignIn: Boolean,
	val username: String?,
)

interface SourceActions {

	fun onPinClick(card: SourceCard)

	fun onRandomClick(card: SourceCard)

	fun onWebsiteClick(card: SourceCard)

	fun onSignInClick(card: SourceCard)

	fun onClearCookiesClick(card: SourceCard)

	fun onRemoveClick(card: SourceCard)
}

@Composable
fun PinButton(card: SourceCard, onClick: () -> Unit) {
	IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
		val isPinned = card.source.isPinned
		Icon(
			painter = painterResource(if (isPinned) Res.drawable.ic_unpin else Res.drawable.ic_pin),
			contentDescription = stringResource(if (isPinned) Res.string.source_unpin else Res.string.source_pin),
		)
	}
}

@Composable
fun SourceFacts(
	card: SourceCard,
	account: SourceAccount?,
	actions: SourceActions,
	modifier: Modifier = Modifier,
) {
	Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
		SourceFactList(
			card = card,
			signIn = when {
				account == null -> stringResource(Res.string.loading_)
				!account.canSignIn -> stringResource(Res.string.source_sign_in_not_needed)
				account.username != null -> account.username
				else -> stringResource(Res.string.source_sign_in_optional)
			},
		)
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			AboutAction(Res.drawable.ic_dice, stringResource(Res.string.source_random), 0) { actions.onRandomClick(card) }
			AboutAction(Res.drawable.ic_web, stringResource(Res.string.source_website), 1) { actions.onWebsiteClick(card) }
		}
	}
}

/** @param signIn null where nobody can sign in yet */
@Composable
fun SourceFactList(card: SourceCard, signIn: String?) {
	Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
		Fact(stringResource(Res.string.language), card.source.languageName())
		Fact(stringResource(Res.string.source_your_manga), libraryText(card))
		Fact(stringResource(Res.string.source_last_used), lastUsedText(card))
		signIn?.let { Fact(stringResource(Res.string.sign_in), it) }
	}
}

@Composable
fun libraryText(card: SourceCard): String = if (card.libraryCount > 0) {
	pluralStringResource(Res.plurals.source_in_library, card.libraryCount, card.libraryCount)
} else {
	stringResource(Res.string.source_none_yet)
}

@Composable
fun lastUsedText(card: SourceCard): String {
	return card.lastUsedAt.takeIf { it > 0L }
		?.let { calculateTimeAgo(Instant.ofEpochMilli(it), showMonths = true) }
		?.text()
		?: stringResource(Res.string.never)
}

@Composable
private fun Fact(name: String, value: String) = FactRow(name, value, nameWidth = 78.dp)

@Composable
private fun AboutAction(icon: DrawableResource, title: String, index: Int, onClick: () -> Unit) {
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

/** @param moreOptions those that only one of the platforms has */
@Composable
fun SourceOptions(
	card: SourceCard,
	account: SourceAccount?,
	settings: SourceSettings,
	actions: SourceActions,
	modifier: Modifier = Modifier,
	moreOptions: @Composable () -> Unit = {},
) {
	var isSlow by remember(settings) { mutableStateOf(settings.isSlowdownEnabled) }
	var isAlertOn by remember(settings) { mutableStateOf(!settings.isCaptchaNotificationsDisabled) }
	// The settings of the source have the same two switches
	LaunchedEffect(settings) {
		settings.changes.collect {
			isSlow = settings.isSlowdownEnabled
			isAlertOn = !settings.isCaptchaNotificationsDisabled
		}
	}
	Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
		OptionSwitch(
			title = stringResource(Res.string.source_slow),
			support = stringResource(Res.string.source_slow_hint),
			isChecked = isSlow,
		) {
			isSlow = it
			settings.isSlowdownEnabled = it
		}
		OptionSwitch(
			title = stringResource(Res.string.source_check_alerts),
			support = stringResource(Res.string.source_check_alerts_hint),
			isChecked = isAlertOn,
		) {
			isAlertOn = it
			settings.isCaptchaNotificationsDisabled = !it
		}
		if (account?.canSignIn == true && account.username == null) {
			SourceOption(stringResource(Res.string.sign_in), Res.drawable.ic_chevron_right) { actions.onSignInClick(card) }
		}
		SourceOption(stringResource(Res.string.clear_cookies)) { actions.onClearCookiesClick(card) }
		moreOptions()
		if (card.canRemove) {
			SourceOption(stringResource(Res.string.source_remove)) { actions.onRemoveClick(card) }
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
fun SourceOption(title: String, trailingIcon: DrawableResource? = null, onClick: () -> Unit) {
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
			trailingIcon?.let { Icon(painterResource(it), contentDescription = null) }
		}
	}
}
