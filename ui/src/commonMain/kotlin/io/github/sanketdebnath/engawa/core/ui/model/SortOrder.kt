package io.github.sanketdebnath.engawa.core.ui.model

import io.github.sanketdebnath.engawa.core.model.SortDirection
import io.github.sanketdebnath.engawa.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.koitharu.kotatsu.parsers.model.SortOrder

val SortOrder.titleRes: StringResource
	get() = when (this) {
		SortOrder.UPDATED -> Res.string.updated
		SortOrder.POPULARITY -> Res.string.popular
		SortOrder.RATING -> Res.string.by_rating
		SortOrder.NEWEST -> Res.string.newest
		SortOrder.ALPHABETICAL -> Res.string.by_name
		SortOrder.ALPHABETICAL_DESC -> Res.string.by_name_reverse
		SortOrder.UPDATED_ASC -> Res.string.updated_long_ago
		SortOrder.POPULARITY_ASC -> Res.string.unpopular
		SortOrder.RATING_ASC -> Res.string.low_rating
		SortOrder.NEWEST_ASC -> Res.string.order_oldest
		SortOrder.ADDED -> Res.string.recently_added
		SortOrder.ADDED_ASC -> Res.string.added_long_ago
		SortOrder.RELEVANCE -> Res.string.by_relevance
		SortOrder.POPULARITY_HOUR -> Res.string.popular_in_hour
		SortOrder.POPULARITY_TODAY -> Res.string.popular_today
		SortOrder.POPULARITY_WEEK -> Res.string.popular_in_week
		SortOrder.POPULARITY_MONTH -> Res.string.popular_in_month
		SortOrder.POPULARITY_YEAR -> Res.string.popular_in_year
	}

val SortOrder.direction: SortDirection
	get() = when (this) {
		SortOrder.UPDATED_ASC,
		SortOrder.POPULARITY_ASC,
		SortOrder.RATING_ASC,
		SortOrder.NEWEST_ASC,
		SortOrder.ADDED_ASC,
		SortOrder.ALPHABETICAL -> SortDirection.ASC

		SortOrder.UPDATED,
		SortOrder.POPULARITY,
		SortOrder.POPULARITY_HOUR,
		SortOrder.POPULARITY_TODAY,
		SortOrder.POPULARITY_WEEK,
		SortOrder.POPULARITY_MONTH,
		SortOrder.POPULARITY_YEAR,
		SortOrder.RATING,
		SortOrder.NEWEST,
		SortOrder.ADDED,
		SortOrder.RELEVANCE,
		SortOrder.ALPHABETICAL_DESC -> SortDirection.DESC
	}
