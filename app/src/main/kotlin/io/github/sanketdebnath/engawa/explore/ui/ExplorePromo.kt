package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga

/** What Explore says about suggestions, above the sources. */
sealed interface ExplorePromo {

	/** Offers to turn suggestions on. */
	data object Tip : ExplorePromo

	data class Suggestions(val manga: List<Manga>) : ExplorePromo
}

fun explorePromo(isEnabled: Boolean, isTipOpen: Boolean, suggestions: List<Manga>): ExplorePromo? = when {
	!isEnabled -> ExplorePromo.Tip.takeIf { isTipOpen }
	suggestions.isNotEmpty() -> ExplorePromo.Suggestions(suggestions)
	else -> null
}

interface ExplorePromoListener {

	/** Either answer closes the tip for good. */
	fun onSuggestionTipResponse(isAccepted: Boolean)

	fun onSuggestionClick(manga: Manga)

	fun onAllSuggestionsClick()
}

// Both forms stay one line high: a taller one would push the Deck into its side by side layout on small phones
@Composable
fun ExplorePromoRow(promo: ExplorePromo, listener: ExplorePromoListener, modifier: Modifier = Modifier) {
	when (promo) {
		ExplorePromo.Tip -> SuggestionTip(listener, modifier)
		is ExplorePromo.Suggestions -> SuggestionStrip(promo.manga, listener, modifier)
	}
}

@Composable
private fun SuggestionTip(listener: ExplorePromoListener, modifier: Modifier) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(26.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 56.dp)
				.padding(start = 16.dp, end = 4.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Text(
				text = stringResource(R.string.suggestions_enable_prompt),
				modifier = Modifier
					.weight(1f)
					.padding(vertical = 4.dp),
				style = MaterialTheme.typography.bodySmall,
			)
			TextButton(
				onClick = { listener.onSuggestionTipResponse(true) },
				// Orange is kept for the next action, which is opening a source
				colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
			) {
				Text(stringResource(R.string.enable))
			}
			IconButton(onClick = { listener.onSuggestionTipResponse(false) }) {
				Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.no_thanks))
			}
		}
	}
}

@Composable
private fun SuggestionStrip(manga: List<Manga>, listener: ExplorePromoListener, modifier: Modifier) {
	Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		LazyRow(Modifier.weight(1f)) {
			items(manga, key = { it.id }) { item ->
				Box(
					modifier = Modifier
						.size(48.dp, 60.dp)
						.clickable(role = Role.Button) { listener.onSuggestionClick(item) }
						.semantics { contentDescription = item.title },
					contentAlignment = Alignment.Center,
				) {
					Cover(
						manga = item,
						coverUrl = item.coverUrl,
						modifier = Modifier
							.size(40.dp, 58.dp)
							.clip(RoundedCornerShape(10.dp)),
					)
				}
			}
		}
		val showAll = stringResource(R.string.show_all)
		TextButton(
			onClick = listener::onAllSuggestionsClick,
			modifier = Modifier.semantics { contentDescription = showAll },
			colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
		) {
			Text(stringResource(R.string.suggestions))
			Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
		}
	}
}
