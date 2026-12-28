package io.github.sanketdebnath.engawa.explore.ui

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
