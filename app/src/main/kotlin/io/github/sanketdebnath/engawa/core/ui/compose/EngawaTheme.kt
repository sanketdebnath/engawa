package io.github.sanketdebnath.engawa.core.ui.compose

import android.content.Context
import androidx.annotation.AttrRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import com.google.android.material.color.MaterialColors
import dev.chrisbanes.haze.HazeState
import io.github.sanketdebnath.engawa.core.util.ext.isNightMode
import androidx.appcompat.R as appcompatR
import com.google.android.material.R as materialR

/** The app's own loader: a default one would skip its proxy, cookies and per-source headers. */
val LocalCoverLoader = staticCompositionLocalOf<ImageLoader> { error("No image loader provided") }

@Composable
fun EngawaTheme(
	imageLoader: ImageLoader,
	glassState: HazeState? = null,
	content: @Composable () -> Unit,
) {
	val context = LocalContext.current
	val configuration = LocalConfiguration.current
	val colors = remember(context, configuration) { context.themeColorScheme() }
	CompositionLocalProvider(
		LocalCoverLoader provides imageLoader,
		LocalGlassState provides glassState,
		// Black unless a surface sets it, and content that lies on a view has no surface
		LocalContentColor provides colors.onSurface,
	) {
		MaterialTheme(colorScheme = colors, typography = EngawaTypography, content = content)
	}
}

/** Reads the activity theme, so the view and Compose screens share one palette in light, dark and AMOLED. */
private fun Context.themeColorScheme(): ColorScheme {
	val base = if (resources.isNightMode) darkColorScheme() else lightColorScheme()
	fun color(@AttrRes attr: Int, fallback: Color) =
		MaterialColors.getColorOrNull(this, attr)?.let(::Color) ?: fallback
	return base.copy(
		primary = color(appcompatR.attr.colorPrimary, base.primary),
		onPrimary = color(materialR.attr.colorOnPrimary, base.onPrimary),
		primaryContainer = color(materialR.attr.colorPrimaryContainer, base.primaryContainer),
		onPrimaryContainer = color(materialR.attr.colorOnPrimaryContainer, base.onPrimaryContainer),
		secondary = color(materialR.attr.colorSecondary, base.secondary),
		onSecondary = color(materialR.attr.colorOnSecondary, base.onSecondary),
		secondaryContainer = color(materialR.attr.colorSecondaryContainer, base.secondaryContainer),
		onSecondaryContainer = color(materialR.attr.colorOnSecondaryContainer, base.onSecondaryContainer),
		tertiary = color(materialR.attr.colorTertiary, base.tertiary),
		onTertiary = color(materialR.attr.colorOnTertiary, base.onTertiary),
		error = color(appcompatR.attr.colorError, base.error),
		onError = color(materialR.attr.colorOnError, base.onError),
		background = color(android.R.attr.colorBackground, base.background),
		onBackground = color(materialR.attr.colorOnBackground, base.onBackground),
		surface = color(materialR.attr.colorSurface, base.surface),
		onSurface = color(materialR.attr.colorOnSurface, base.onSurface),
		surfaceVariant = color(materialR.attr.colorSurfaceVariant, base.surfaceVariant),
		onSurfaceVariant = color(materialR.attr.colorOnSurfaceVariant, base.onSurfaceVariant),
		inverseSurface = color(materialR.attr.colorSurfaceInverse, base.inverseSurface),
		inverseOnSurface = color(materialR.attr.colorOnSurfaceInverse, base.inverseOnSurface),
		outline = color(materialR.attr.colorOutline, base.outline),
		outlineVariant = color(materialR.attr.colorOutlineVariant, base.outlineVariant),
		surfaceContainerLowest = color(materialR.attr.colorSurfaceContainerLowest, base.surfaceContainerLowest),
		surfaceContainerLow = color(materialR.attr.colorSurfaceContainerLow, base.surfaceContainerLow),
		surfaceContainer = color(materialR.attr.colorSurfaceContainer, base.surfaceContainer),
		surfaceContainerHigh = color(materialR.attr.colorSurfaceContainerHigh, base.surfaceContainerHigh),
		surfaceContainerHighest = color(materialR.attr.colorSurfaceContainerHighest, base.surfaceContainerHighest),
	)
}

private const val TITLE_WIDTH = 112f

// Recent Android versions ship Roboto Flex. Where it is missing, Compose falls back to the system font.
private fun robotoFlex(weight: Int, width: Float) = FontFamily(
	Font(
		familyName = DeviceFontFamilyName("roboto-flex"),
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

/** The name in a row, lighter than a section title. */
internal val RowTitleStyle = style(16, 21, 620)

private val EngawaTypography = Typography(
	// Large figures, such as space to clear
	displaySmall = style(62, 64, 790, 116f),
	headlineMedium = style(28, 34, 720, TITLE_WIDTH),
	// Title under the Deck
	headlineSmall = style(25, 29, 760, TITLE_WIDTH).copy(letterSpacing = (-0.01).em),
	// Screen title
	titleLarge = style(24, 29, 720, TITLE_WIDTH),
	// Main action
	titleMedium = style(18, 24, 720),
	// Section
	titleSmall = style(16, 21, 700),
	bodyLarge = style(15, 22, 400),
	bodyMedium = style(14, 19, 400),
	bodySmall = style(13, 17, 400),
	labelLarge = style(15, 20, 660),
	labelMedium = style(14, 18, 620),
	labelSmall = style(12, 16, 620),
)
