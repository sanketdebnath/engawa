package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FittingTextTest {

	@get:Rule
	val compose = createComposeRule()

	private val style = TextStyle(fontSize = 30.sp)

	@Test
	fun wordIsNotSplit() {
		val layout = layoutOf("Categories") { shrinkToFit(style) }
		assertEquals(1, layout.lineCount)
		assertFalse(layout.hasVisualOverflow)
	}

	@Test
	fun longTitleIsCutAtItsUsualSize() {
		val layout = layoutOf("A cat and a dog and a hen and a cow and a pig") { keepWordsWhole(style) }
		assertEquals(style.fontSize, layout.layoutInput.style.fontSize)
		assertTrue(layout.isLineEllipsized(1))
	}

	@Test
	fun wordTooLongForAnySizeKeepsTheUsualSize() {
		val layout = layoutOf("Donaudampfschifffahrtsgesellschaft") { keepWordsWhole(style) }
		assertEquals(style.fontSize, layout.layoutInput.style.fontSize)
	}

	private fun layoutOf(text: String, autoSize: @Composable () -> TextAutoSize): TextLayoutResult {
		lateinit var result: TextLayoutResult
		compose.setContent {
			Text(
				text = text,
				modifier = Modifier.width(110.dp),
				autoSize = autoSize(),
				style = style,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
				onTextLayout = { result = it },
			)
		}
		compose.waitForIdle()
		return result
	}
}
