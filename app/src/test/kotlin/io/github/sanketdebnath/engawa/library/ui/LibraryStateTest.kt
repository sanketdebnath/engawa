package io.github.sanketdebnath.engawa.library.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.InfoModel
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.LoadingFooter
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.QuickFilter
import io.github.sanketdebnath.engawa.list.ui.model.toErrorState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_incognito
import io.github.sanketdebnath.engawa.ui.resources.incognito_mode
import io.github.sanketdebnath.engawa.ui.resources.incognito_mode_hint
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import io.github.sanketdebnath.engawa.ui.resources.text_empty_holder_secondary_filtered
import org.koitharu.kotatsu.parsers.model.Manga

class LibraryStateTest {

	private val empty = EmptyState(
		textPrimary = Res.string.nothing_found,
		textSecondary = Res.string.text_empty_holder_secondary_filtered,
		icon = Res.drawable.ic_add,
	)

	@Test
	fun `loading while nothing is known`() {
		assertEquals(LibraryContent.Loading, listOf(LoadingState).toLibraryState().content)
	}

	@Test
	fun `empty list keeps its filters`() {
		val state = listOf(QuickFilter(listOf(ChipsView.ChipModel(title = "a", isChecked = true))), empty).toLibraryState()
		assertEquals(LibraryContent.Empty(empty), state.content)
		assertTrue(state.hasActiveFilter)
	}

	@Test
	fun `error is not hidden`() {
		val error = IllegalStateException("x").toErrorState()
		assertEquals(LibraryContent.Failed(error), listOf(error).toLibraryState().content)
	}

	@Test
	fun `covers drop repeated titles and keep headers and notices`() {
		val info = InfoModel("key", Res.string.incognito_mode, Res.string.incognito_mode_hint, Res.drawable.ic_incognito)
		val state = listOf(info, ListHeader("Today"), manga(1), manga(2), ListHeader("Before"), manga(1), LoadingFooter())
			.toLibraryState()
		val covers = state.content as LibraryContent.Covers
		assertEquals(listOf(1L, 2L), covers.manga.map { it.id })
		assertEquals(4, covers.rows.size)
		assertEquals(listOf(info), state.notices)
		assertEquals(LoadingFooter(), state.footer)
	}

	private fun manga(id: Long) = MangaCompactListModel(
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
		override = null,
		subtitle = "",
		counter = 0,
	)
}
