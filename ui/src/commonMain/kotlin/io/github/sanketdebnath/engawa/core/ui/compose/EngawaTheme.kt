package io.github.sanketdebnath.engawa.core.ui.compose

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import dev.chrisbanes.haze.HazeState

/** The app's own loader: a default one would skip its proxy, cookies and per-source headers. */
val LocalCoverLoader = staticCompositionLocalOf<ImageLoader> { error("No image loader provided") }

@Composable
fun EngawaTheme(
	imageLoader: ImageLoader,
	colors: ColorScheme,
	typography: Typography,
	glassState: HazeState?,
	content: @Composable () -> Unit,
) {
	CompositionLocalProvider(
		LocalCoverLoader provides imageLoader,
		LocalGlassState provides glassState,
		// Black unless a surface sets it, and content that lies on a view has no surface
		LocalContentColor provides colors.onSurface,
	) {
		MaterialTheme(colorScheme = colors, typography = typography, content = content)
	}
}

/** Ink, paper and vermilion. The roles are described in DESIGN.md. */
val InkColors = engawaColors(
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

val PaperColors = engawaColors(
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

/** The width of the letters in titles. */
const val TITLE_WIDTH = 112f

/** The system knows this word in more languages than the app. */
@Composable
expect fun cancelText(): String

expect fun robotoFlex(weight: Int, width: Float): FontFamily

fun textStyle(size: Int, lineHeight: Int, weight: Int, width: Float = 100f) = TextStyle(
	fontFamily = robotoFlex(weight, width),
	fontWeight = FontWeight(weight),
	fontSize = size.sp,
	lineHeight = lineHeight.sp,
)

/** The name in a row, lighter than a section title. */
val RowTitleStyle = textStyle(16, 21, 620)

/** For phones and tablets. The desktop window has its own sizes. */
val TouchTypography = Typography(
	// Large figures, such as space to clear
	displaySmall = textStyle(62, 64, 790, 116f),
	headlineMedium = textStyle(28, 34, 720, TITLE_WIDTH),
	// Title under the Deck
	headlineSmall = textStyle(25, 29, 760, TITLE_WIDTH).copy(letterSpacing = (-0.01).em),
	// Screen title
	titleLarge = textStyle(24, 29, 720, TITLE_WIDTH),
	// Main action
	titleMedium = textStyle(18, 24, 720),
	// Section
	titleSmall = textStyle(16, 21, 700),
	bodyLarge = textStyle(15, 22, 400),
	bodyMedium = textStyle(14, 19, 400),
	bodySmall = textStyle(13, 17, 400),
	labelLarge = textStyle(15, 20, 660),
	labelMedium = textStyle(14, 18, 620),
	labelSmall = textStyle(12, 16, 620),
)
