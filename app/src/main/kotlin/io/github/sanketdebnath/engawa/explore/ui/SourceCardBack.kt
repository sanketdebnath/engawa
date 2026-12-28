package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.SourceSettings
import io.github.sanketdebnath.engawa.core.ui.compose.CardTab
import io.github.sanketdebnath.engawa.explore.data.SourceCard

interface SourceCardListener : SourceActions {

	fun onShortcutClick(card: SourceCard)

	fun onMoreSettingsClick(card: SourceCard)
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
			PinButton(card) { listener.onPinClick(card) }
		}
		val scroll = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
		if (isOptions) {
			AllSourceOptions(card, account, listener, scroll.padding(start = 10.dp, end = 10.dp, bottom = 14.dp))
		} else {
			SourceFacts(
				card = card,
				account = account,
				actions = listener,
				modifier = scroll.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp),
			)
		}
	}
}

/** With those that only Android has. */
@Composable
internal fun AllSourceOptions(
	card: SourceCard,
	account: SourceAccount?,
	listener: SourceCardListener,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val settings = remember(card.source.name) { SourceSettings(context, card.source) }
	SourceOptions(card, account, settings, listener, modifier) {
		SourceOption(stringResource(R.string.create_shortcut)) { listener.onShortcutClick(card) }
		SourceOption(stringResource(R.string.source_more_settings)) { listener.onMoreSettingsClick(card) }
	}
}
