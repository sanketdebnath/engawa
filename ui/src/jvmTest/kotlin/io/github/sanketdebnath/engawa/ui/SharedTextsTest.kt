package io.github.sanketdebnath.engawa.ui

import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.allPluralStringResources
import io.github.sanketdebnath.engawa.ui.resources.allStringResources
import io.github.sanketdebnath.engawa.ui.resources.hours
import io.github.sanketdebnath.engawa.ui.resources.settings_lock_off_text
import io.github.sanketdebnath.engawa.ui.resources.speed_value
import io.github.sanketdebnath.engawa.ui.resources.stats_duration_hours_minutes
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/** The texts come from the Android app and are converted while building. */
class SharedTextsTest {

	private val systemLocale = Locale.getDefault()

	@Before
	fun useEnglish() = Locale.setDefault(Locale.UK)

	@After
	fun restoreLocale() = Locale.setDefault(systemLocale)

	@Test
	fun argumentsAreFilledIn() = runBlocking {
		assertEquals("x1.5", getString(Res.string.speed_value, "1.5"))
		assertEquals("2 h 5 min", getString(Res.string.stats_duration_hours_minutes, 2, 5))
		assertEquals("1 hour", getPluralString(Res.plurals.hours, 1, 1))
		assertEquals("3 hours", getPluralString(Res.plurals.hours, 3, 3))
	}

	@Test
	fun nothingOfAndroidsSyntaxIsLeft() = runBlocking {
		val leftOver = Regex("""\\['"@?]|%[-,.0-9]*[sdf]|%\d+\$[-,.0-9]*[df]|%%""")
		val broken = Res.allStringResources.mapValues { getString(it.value) }.filterValues { leftOver in it }
		assertTrue(broken.toString(), broken.isEmpty())
		assertTrue(Res.allStringResources.size > 1400)
		assertTrue(Res.allPluralStringResources.isNotEmpty())
	}

	@Test
	fun translationsAreFound() = runBlocking {
		val english = getString(Res.string.settings_lock_off_text)
		// Android keeps Hebrew under the old code of the language
		for (language in listOf("de", "he", "id")) {
			Locale.setDefault(Locale.forLanguageTag(language))
			val translated = Res.allStringResources.values.count { getString(it) != englishText(it) }
			assertTrue("$language: $translated", translated > 0)
		}
		Locale.setDefault(Locale.UK)
		assertEquals(english, getString(Res.string.settings_lock_off_text))
	}

	private suspend fun englishText(text: org.jetbrains.compose.resources.StringResource): String {
		val current = Locale.getDefault()
		Locale.setDefault(Locale.UK)
		return getString(text).also { Locale.setDefault(current) }
	}
}
