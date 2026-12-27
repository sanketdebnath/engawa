package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.ImageLoader

/** Loads covers. */
val LocalCoverLoader = staticCompositionLocalOf<ImageLoader> { error("No image loader provided") }

/** Ink, paper and vermilion. The roles are described in DESIGN.md. */
private val Dark = engawaColors(
	base = darkColorScheme(),
	primary = Color(0xFFE0623F),
	onPrimary = Color(0xFF14110D),
	ground = Color(0xFF14110D),
	surface = Color(0xFF1F1A14),
	raised = Color(0xFF2B251C),
	selected = Color(0xFF3D3528),
	text = Color(0xFFE9E2D3),
	mutedText = Color(0xFFACA393),
	outline = Color(0xFF8A8070),
)

private val Light = engawaColors(
	base = lightColorScheme(),
	primary = Color(0xFFA93A24),
	onPrimary = Color(0xFFFAF6EC),
	ground = Color(0xFFF1ECDF),
	surface = Color(0xFFFAF6EC),
	raised = Color(0xFFE4DCC8),
	selected = Color(0xFFD3C9B0),
	text = Color(0xFF1C1812),
	mutedText = Color(0xFF5A5246),
	outline = Color(0xFF7A705F),
)

@Composable
fun EngawaTheme(
	coverLoader: ImageLoader,
	isDark: Boolean = isSystemInDarkTheme(),
	content: @Composable () -> Unit,
) {
	val colors = if (isDark) Dark else Light
	CompositionLocalProvider(
		LocalCoverLoader provides coverLoader,
		LocalContentColor provides colors.onSurface,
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
	) {
		MaterialTheme(colorScheme = colors, typography = EngawaTypography, content = content)
	}
}

private fun engawaColors(
	base: ColorScheme,
	primary: Color,
	onPrimary: Color,
	ground: Color,
	surface: Color,
	raised: Color,
	selected: Color,
	text: Color,
	mutedText: Color,
	outline: Color,
) = base.copy(
	primary = primary,
	onPrimary = onPrimary,
	primaryContainer = selected,
	onPrimaryContainer = text,
	secondary = text,
	onSecondary = ground,
	secondaryContainer = selected,
	onSecondaryContainer = text,
	tertiary = mutedText,
	onTertiary = ground,
	background = ground,
	onBackground = text,
	surface = ground,
	onSurface = text,
	surfaceVariant = raised,
	onSurfaceVariant = mutedText,
	inverseSurface = text,
	inverseOnSurface = ground,
	outline = outline,
	outlineVariant = selected,
	surfaceContainerLowest = ground,
	surfaceContainerLow = surface,
	surfaceContainer = surface,
	surfaceContainerHigh = raised,
	surfaceContainerHighest = selected,
)

private const val TITLE_WIDTH = 112f

private fun robotoFlex(weight: Int, width: Float) = FontFamily(
	Font(
		resource = "font/RobotoFlex.ttf",
		weight = FontWeight(weight),
		variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
	),
)

private fun style(size: Int, lineHeight: Int, weight: Int, width: Float = 100f) = TextStyle(
	fontFamily = robotoFlex(weight, width),
	fontWeight = FontWeight(weight),
	fontSize = size.sp,
	lineHeight = lineHeight.sp,
)

private val EngawaTypography = Typography(
	// Title of a page
	headlineLarge = style(32, 38, 770, 114f).copy(letterSpacing = (-0.02).em),
	// Title of the pane
	headlineMedium = style(27, 32, 760, TITLE_WIDTH).copy(letterSpacing = (-0.01).em),
	headlineSmall = style(25, 29, 760, TITLE_WIDTH).copy(letterSpacing = (-0.01).em),
	// Number of a chapter
	titleLarge = style(19, 24, 740),
	// Main action
	titleMedium = style(18, 24, 720),
	// Section
	titleSmall = style(16, 21, 700),
	bodyLarge = style(15, 23, 400),
	bodyMedium = style(14, 19, 400),
	bodySmall = style(13, 17, 500),
	// Name in a row
	labelLarge = style(16, 21, 620),
	labelMedium = style(15, 20, 650),
	labelSmall = style(13, 17, 600),
)
