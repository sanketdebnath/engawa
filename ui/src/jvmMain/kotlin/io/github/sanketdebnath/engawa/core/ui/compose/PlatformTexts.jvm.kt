package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
actual fun dateText(date: LocalDate): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).format(date)

@Composable
actual fun selectAllText(): String = "Select all"

@Composable
actual fun pluginName(source: ExternalMangaSource): String = source.authority
