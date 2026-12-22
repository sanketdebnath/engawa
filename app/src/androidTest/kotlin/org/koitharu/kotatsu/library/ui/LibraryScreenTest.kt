package org.koitharu.kotatsu.library.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.UnknownMangaSource
import org.koitharu.kotatsu.core.ui.compose.EngawaTheme
import org.koitharu.kotatsu.list.domain.ListFilterOption
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.list.ui.model.MangaCompactListModel
import org.koitharu.kotatsu.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga

@RunWith(AndroidJUnit4::class)
class LibraryScreenTest {

	@get:Rule
	val compose = createComposeRule()

	private val context = InstrumentationRegistry.getInstrumentation().targetContext
	private var items by mutableStateOf(listOf(manga(1), manga(2)))
	private var isTurned = false

	/** Undoing a removal adds a card while the Deck is on screen, which used to crash the pager. */
	@Test
	fun listCanGrowAndShrinkWhileShown() {
		showDeck()
		assertCurrent("Title 1")
		compose.runOnIdle { items = listOf(manga(3), manga(1), manga(2), manga(4)) }
		assertCurrent("Title 1")
		compose.runOnIdle { items = listOf(manga(4)) }
		assertCurrent("Title 4")
	}

	/** A card without a cover repeats the title, so the caption is the last match. */
	private fun assertCurrent(title: String) {
		compose.onAllNodesWithText(title).onLast().assertIsDisplayed()
	}

	@Test
	fun cardTurnsOverAndBack() {
		showDeck()
		compose.onNodeWithContentDescription(context.getString(R.string.deck_show_back)).performClick()
		compose.onNodeWithText(context.getString(R.string.about)).assertIsDisplayed()
		compose.runOnIdle { assertEquals(true, isTurned) }
		compose.onNodeWithContentDescription(context.getString(R.string.deck_show_cover)).performClick()
		compose.runOnIdle { assertEquals(false, isTurned) }
	}

	private fun showDeck() = compose.setContent {
		EngawaTheme(ImageLoader(context)) {
			LibraryScreen(
				title = "Library",
				menu = emptyList(),
				state = items.toLibraryState(),
				isGrid = false,
				gridScale = 1f,
				actions = LibraryAction.entries,
				progress = null,
				back = DeckBack.Failed(IllegalStateException()),
				scrollToStart = emptyFlow(),
				firstCoverAction = null,
				onCardChange = { _, turned -> isTurned = turned },
				onRetryBack = {},
				listener = NoOpListener,
			)
		}
	}

	private fun manga(id: Long): MangaListModel = MangaCompactListModel(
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

	private object NoOpListener : LibraryListener {
		override fun onSearchClick() = Unit
		override fun onSettingsClick() = Unit
		override fun onGridToggle() = Unit
		override fun onLoadMore() = Unit
		override fun onRead(item: MangaListModel, progress: DeckProgress?) = Unit
		override fun onChapterClick(item: MangaListModel, chapterId: Long) = Unit
		override fun onOpenDetails(item: MangaListModel) = Unit
		override fun onFavouriteClick(item: MangaListModel) = Unit
		override fun onDownloadClick(item: MangaListModel) = Unit
		override fun onFilterClick(option: ListFilterOption) = Unit
		override fun onEmptyActionClick(state: EmptyState) = Unit
		override fun onRetryClick(error: Throwable) = Unit
		override fun onNoticePrimaryClick() = Unit
		override fun onNoticeSecondaryClick() = Unit
		override fun onSelectionAction(action: LibraryAction, items: List<MangaListModel>) = Unit
		override fun onSelectionModeChanged(isSelecting: Boolean) = Unit
	}
}
