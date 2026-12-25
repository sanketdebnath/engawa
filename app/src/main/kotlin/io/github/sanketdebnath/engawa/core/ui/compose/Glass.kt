package io.github.sanketdebnath.engawa.core.ui.compose

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

private const val GLASS_FILL = 0.62f
private const val GLASS_EDGE = 0.14f

/** Text on glass over a page or cover needs a denser fill, as anything can be behind it. */
const val GLASS_FILL_OVER_PAGES = 0.84f

/** What glass surfaces blur. Null means that they are solid. */
val LocalGlassState = compositionLocalOf<HazeState?> { null }

val LocalGlassFill = compositionLocalOf { GLASS_FILL }

/** Older versions cannot blur in real time, so they always get solid surfaces. */
val isGlassSupported: Boolean
	get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Marks the content that glass surfaces above it blur. */
@Composable
fun Modifier.glassSource(): Modifier {
	val state = LocalGlassState.current ?: return this
	return hazeSource(state)
}

/** The actions of a form, at the bottom of the screen where the thumb is. The form ends above them. */
@Composable
fun BottomActions(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
	// Nothing passes below, so glass would have nothing to blur and be empty
	CompositionLocalProvider(LocalGlassState provides null) {
		GlassSurface(
			shape = RoundedCornerShape(40.dp),
			modifier = modifier
				.padding(12.dp)
				.widthIn(max = 480.dp)
				.fillMaxWidth(),
		) {
			Row(
				modifier = Modifier.padding(8.dp),
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				verticalAlignment = Alignment.CenterVertically,
				content = content,
			)
		}
	}
}

/** A floating bar: glass when it is on and supported, otherwise the same bar in a solid colour. */
@Composable
fun GlassSurface(
	shape: Shape,
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val state = LocalGlassState.current
	if (state == null) {
		Surface(
			modifier = modifier,
			shape = shape,
			color = colors.surfaceContainerHigh,
			contentColor = colors.onSurface,
			shadowElevation = 6.dp,
			content = content,
		)
		return
	}
	val fill = LocalGlassFill.current
	val style = remember(colors.surface, colors.surfaceContainerHigh, fill) {
		HazeBlurStyle {
			blurRadius(22.dp)
			noiseFactor(0f)
			backgroundColor(colors.surface)
			colorEffects(listOf(HazeColorEffect.tint(colors.surfaceContainerHigh.copy(alpha = fill))))
		}
	}
	Surface(
		modifier = modifier
			.clip(shape)
			.hazeBlur(input = HazeInput.Sources(state), style = style),
		shape = shape,
		color = Color.Transparent,
		contentColor = colors.onSurface,
		border = BorderStroke(1.dp, colors.onSurface.copy(alpha = GLASS_EDGE)),
		content = content,
	)
}
