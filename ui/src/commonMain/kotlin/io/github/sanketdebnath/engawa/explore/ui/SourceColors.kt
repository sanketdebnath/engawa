package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.ui.graphics.Color
import org.koitharu.kotatsu.parsers.model.MangaSource

/** Fixed colours from the design. White text is readable on each of them. */
private val SourceColors = listOf(
	Color(0xFF8A3C1F),
	Color(0xFF1D6B4D),
	Color(0xFF7A1F33),
	Color(0xFF2B4F86),
	Color(0xFF8A5A12),
	Color(0xFF5A3F8A),
	Color(0xFF2C6480),
	Color(0xFF4D6B2A),
)

val AddSourceColor = Color(0xFF4A4236)

/** The same source always gets the same colour. */
fun MangaSource.cardColor(): Color = SourceColors[name.hashCode().mod(SourceColors.size)]
