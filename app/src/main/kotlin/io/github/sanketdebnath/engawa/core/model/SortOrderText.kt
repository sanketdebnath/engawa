package io.github.sanketdebnath.engawa.core.model

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder

@get:StringRes
val ListSortOrder.titleResId: Int
	get() = when (this) {
		ListSortOrder.NEWEST -> R.string.order_added
		ListSortOrder.OLDEST -> R.string.order_oldest
		ListSortOrder.PROGRESS -> R.string.progress
		ListSortOrder.UNREAD -> R.string.unread
		ListSortOrder.ALPHABETIC -> R.string.by_name
		ListSortOrder.ALPHABETIC_REVERSE -> R.string.by_name_reverse
		ListSortOrder.RATING -> R.string.by_rating
		ListSortOrder.RELEVANCE -> R.string.by_relevance
		ListSortOrder.NEW_CHAPTERS -> R.string.new_chapters
		ListSortOrder.LAST_READ -> R.string.last_read
		ListSortOrder.LONG_AGO_READ -> R.string.long_ago_read
		ListSortOrder.UPDATED -> R.string.updated
	}

@get:StringRes
val SourcesSortOrder.titleResId: Int
	get() = when (this) {
		SourcesSortOrder.ALPHABETIC -> R.string.by_name
		SourcesSortOrder.POPULARITY -> R.string.popular
		SourcesSortOrder.MANUAL -> R.string.manual
		SourcesSortOrder.LAST_USED -> R.string.last_used
	}
