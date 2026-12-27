package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import java.time.LocalDate

@Composable
expect fun dateText(date: LocalDate): String

/** How many days ago [time] was, or the date if that is long past. */
@Composable
expect fun relativeDateText(time: Long): String

/** The system knows this in more languages than the app. */
@Composable
expect fun selectAllText(): String

/** Says why something failed. Which errors there are depends on the platform, so each sets its own. */
val LocalErrorText = staticCompositionLocalOf<@Composable (Throwable) -> String> { { it.message.orEmpty() } }

@Composable
fun errorText(error: Throwable): String = LocalErrorText.current(error)

/** Plugins are apps of their own on Android. Desktop has none, but a restored backup can still name them. */
@Composable
expect fun pluginName(source: ExternalMangaSource): String
