package io.github.sanketdebnath.engawa.core.ui.compose

import android.content.Context
import androidx.annotation.AttrRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import coil3.ImageLoader
import com.google.android.material.color.MaterialColors
import dev.chrisbanes.haze.HazeState
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.isNightMode
import androidx.appcompat.R as appcompatR
import com.google.android.material.R as materialR

@Composable
fun EngawaTheme(
	imageLoader: ImageLoader,
	glassState: HazeState? = null,
	content: @Composable () -> Unit,
) {
	val context = LocalContext.current
	val configuration = LocalConfiguration.current
	val colors = remember(context, configuration) { context.themeColorScheme() }
	CompositionLocalProvider(LocalErrorText provides { it.getDisplayMessage(LocalResources.current) }) {
		EngawaTheme(imageLoader, colors, TouchTypography, glassState, content)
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
