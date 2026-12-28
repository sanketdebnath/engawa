package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.em
import coil3.ImageLoader
import io.github.sanketdebnath.engawa.core.ui.compose.InkColors
import io.github.sanketdebnath.engawa.core.ui.compose.LocalErrorText
import io.github.sanketdebnath.engawa.core.ui.compose.PaperColors
import io.github.sanketdebnath.engawa.core.ui.compose.TITLE_WIDTH
import io.github.sanketdebnath.engawa.core.ui.compose.textStyle
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme as SharedTheme

@Composable
fun EngawaTheme(
	coverLoader: ImageLoader,
	isDark: Boolean = isSystemInDarkTheme(),
	content: @Composable () -> Unit,
) {
	val colors = if (isDark) InkColors else PaperColors
	CompositionLocalProvider(
		LocalContextMenuRepresentation provides DefaultContextMenuRepresentation(
			backgroundColor = colors.surfaceContainerHighest,
			textColor = colors.onSurface,
			itemHoverColor = colors.onSurface.copy(alpha = 0.1f),
		),
		// The default is black, which disappears on ink
		LocalScrollbarStyle provides defaultScrollbarStyle().copy(
			unhoverColor = colors.onSurface.copy(alpha = 0.25f),
			hoverColor = colors.onSurface.copy(alpha = 0.5f),
		),
		LocalErrorText provides { failureText(it) },
	) {
		SharedTheme(coverLoader, colors, WindowTypography, glassState = null, content)
	}
}

/** A window is read from further away than a phone and has more levels on one screen. */
private val WindowTypography = Typography(
	// Large figures, such as the time read
	displaySmall = textStyle(62, 64, 790, 116f),
	// Title of a page
	headlineLarge = textStyle(32, 38, 770, 114f).copy(letterSpacing = (-0.02).em),
	// Title of the pane
	headlineMedium = textStyle(27, 32, 760, TITLE_WIDTH).copy(letterSpacing = (-0.01).em),
	headlineSmall = textStyle(25, 29, 760, TITLE_WIDTH).copy(letterSpacing = (-0.01).em),
	// Number of a chapter
	titleLarge = textStyle(19, 24, 740),
	// Main action
	titleMedium = textStyle(18, 24, 720),
	// Section
	titleSmall = textStyle(16, 21, 700),
	bodyLarge = textStyle(15, 23, 400),
	bodyMedium = textStyle(14, 19, 400),
	bodySmall = textStyle(13, 17, 500),
	// Name in a row
	labelLarge = textStyle(16, 21, 620),
	labelMedium = textStyle(15, 20, 650),
	labelSmall = textStyle(13, 17, 600),
)
