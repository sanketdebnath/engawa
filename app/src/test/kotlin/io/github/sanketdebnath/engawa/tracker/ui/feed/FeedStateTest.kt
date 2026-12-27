package io.github.sanketdebnath.engawa.tracker.ui.feed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.empty_feed_title
import io.github.sanketdebnath.engawa.ui.resources.text_feed_holder

class FeedStateTest {

	@Test
	fun `items are grouped under their header`() {
		val today = ListHeader("Today")
		val before = ListHeader("Before")
		val state = listOf(today, item(1), item(2), before, item(3)).toFeedState()
		assertEquals(listOf(today, before), state.groups.map { it.header })
		assertEquals(listOf(listOf(1L, 2L), listOf(3L)), state.groups.map { group -> group.items.map { it.id } })
		assertNull(state.message)
	}

	@Test
	fun `a header without items is dropped`() {
		assertEquals(1, listOf(ListHeader("Today"), ListHeader("Before"), item(1)).toFeedState().groups.size)
	}

	@Test
	fun `loading and empty are passed on`() {
		val empty = EmptyState(textPrimary = Res.string.empty_feed_title, textSecondary = Res.string.text_feed_holder)
		assertEquals(LoadingState, listOf(LoadingState).toFeedState().message)
		assertEquals(empty, listOf(empty).toFeedState().message)
	}

	private fun item(id: Long) = FeedItem(
		id = id,
		override = null,
		manga = Manga(
			id = id,
			title = "Title $id",
			altTitles = emptySet(),
			url = "/$id",
			publicUrl = "https://example.org/$id",
			rating = 0f,
			contentRating = null,
			coverUrl = null,
			tags = emptySet(),
			state = null,
			authors = emptySet(),
			source = UnknownMangaSource,
		),
		count = 1,
		isNew = false,
	)
}
