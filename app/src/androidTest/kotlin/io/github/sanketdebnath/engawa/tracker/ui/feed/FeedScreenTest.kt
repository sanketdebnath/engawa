package io.github.sanketdebnath.engawa.tracker.ui.feed

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.UpdatedMangaHeader

@RunWith(AndroidJUnit4::class)
class FeedScreenTest {

	@get:Rule
	val compose = createComposeRule()

	private val context = InstrumentationRegistry.getInstrumentation().targetContext
	private var readId = 0L
	private var openedId = 0L

	@Test
	fun coversReadAndRowsOpen() {
		val content = listOf(
			UpdatedMangaHeader(listOf(updated(1, "Paper Lantern District", 3), updated(2, "Kitchen at World’s End", 1))),
			ListHeader("Yesterday"),
			logged(3, "The Cartographer’s Daughter", 3, isNew = true),
			logged(4, "The Last Ferry to Oki", 1, isNew = false),
			ListHeader("Saturday"),
			logged(5, "Night Bus 47", 1, isNew = false),
		)
		compose.setContent {
			EngawaTheme(ImageLoader(context)) {
				FeedScreen(content, isRefreshing = false, menu = emptyList(), emptyFlow(), listener)
			}
		}
		compose.onNodeWithText(context.resources.getQuantityString(R.plurals.new_chapters, 4, 4)).assertIsDisplayed()
		compose.onNodeWithText("Yesterday").assertIsDisplayed()
		compose.onNodeWithContentDescription(context.getString(R.string.feed_read, "Paper Lantern District")).performClick()
		compose.onNodeWithText("The Last Ferry to Oki").performClick()
		compose.runOnIdle {
			assertEquals(1L, readId)
			assertEquals(4L, openedId)
		}
	}

	private fun manga(id: Long, title: String) = Manga(
		id = id,
		title = title,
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
	)

	private fun updated(id: Long, title: String, count: Int) =
		MangaCompactListModel(manga(id, title), override = null, subtitle = "", counter = count)

	private fun logged(id: Long, title: String, count: Int, isNew: Boolean) =
		FeedItem(id, override = null, manga = manga(id, title), count = count, isNew = isNew)

	private val listener = object : FeedListener {
		override fun onRefresh() = Unit
		override fun onLoadMore() = Unit
		override fun onFilterClick(option: ListFilterOption) = Unit
		override fun onReadClick(item: MangaListModel) {
			readId = item.id
		}

		override fun onDetailsClick(item: MangaListModel) {
			openedId = item.id
		}

		override fun onItemClick(item: FeedItem) {
			openedId = item.id
		}

		override fun onSearchClick() = Unit
		override fun onSettingsClick() = Unit
		override fun onGridToggle() = Unit
	}
}
