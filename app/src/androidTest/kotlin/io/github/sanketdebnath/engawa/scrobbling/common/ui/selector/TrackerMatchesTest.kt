package io.github.sanketdebnath.engawa.scrobbling.common.ui.selector

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerManga

@RunWith(AndroidJUnit4::class)
class TrackerMatchesTest {

	@get:Rule
	val compose = createComposeRule()

	private var chosenId = 0L

	/** A swipe about as long as a cover used to leave the choice where it was. */
	@Test
	fun everySwipeMovesOneCover() {
		compose.setContent {
			EngawaTheme(ImageLoader(InstrumentationRegistry.getInstrumentation().targetContext)) {
				TrackerMatches(
					matches = (1L..6L).map(::match),
					linkedId = 1L,
					onCurrentChange = { chosenId = it.id },
					onReachEnd = {},
				)
			}
		}
		listOf(0.6f, 0.95f, 1f, 1.05f, 1.2f).forEachIndexed { index, coverWidths ->
			val current = index + 1L
			compose.onNodeWithContentDescription("Title $current").performTouchInput {
				val reach = width * coverWidths / 2
				swipe(center + Offset(reach, 0f), center - Offset(reach, 0f), durationMillis = 150)
			}
			compose.runOnIdle { assertEquals("after $coverWidths covers", current + 1, chosenId) }
		}
	}

	private fun match(id: Long) = ScrobblerManga(
		id = id,
		name = "Title $id",
		altName = null,
		cover = null,
		url = "https://example.org/$id",
		isBestMatch = false,
	)
}
