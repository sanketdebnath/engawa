package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.library.ui.OutlinedDeck
import io.github.sanketdebnath.engawa.library.ui.PaneSurface

/** Both sides of the back of a source card, beside the Deck on wide windows. */
@Composable
internal fun SourcePane(
	item: SourceDeckItem,
	width: Int,
	account: SourceAccount?,
	listener: SourceCardListener,
) = PaneSurface(width) {
	when (item) {
		is SourceDeckItem.Add -> OutlinedDeck(
			icon = R.drawable.ic_add,
			title = item.title(),
			text = stringResource(R.string.source_add_hint),
			action = null,
			onAction = {},
			modifier = Modifier.padding(vertical = 24.dp),
		)

		// Another source starts at the top again
		is SourceDeckItem.Source -> key(item.card.source.name) {
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(20.dp),
				verticalArrangement = Arrangement.spacedBy(18.dp),
			) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(14.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					SourceMark(item.card.source, 56.dp)
					Text(
						text = item.title(),
						modifier = Modifier
							.weight(1f)
							.semantics { heading() },
						style = MaterialTheme.typography.headlineSmall,
						maxLines = 3,
						overflow = TextOverflow.Ellipsis,
					)
					PinButton(item.card) { listener.onPinClick(item.card) }
				}
				SourceFacts(item.card, account, listener)
				Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
					SectionTitle(stringResource(R.string.options))
					AllSourceOptions(item.card, account, listener)
				}
			}
		}
	}
}
