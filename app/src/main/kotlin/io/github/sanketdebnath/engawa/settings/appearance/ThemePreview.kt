package io.github.sanketdebnath.engawa.settings.appearance

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.isNightMode
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga

private enum class PreviewTheme(@StringRes val title: Int, val isNight: Boolean) {
	LIGHT(R.string.light, false),
	DARK(R.string.dark, true),
	BLACK(R.string.color_black, true),
}

private class PreviewColors(val ground: Color, val surface: Color, val text: Color, val action: Color)

/**
 * The one palette in its three grounds, with the one in use outlined. It only shows, the choices below change
 * it.
 */
@Composable
internal fun ThemePreview(manga: Manga?, isAmoled: Boolean) {
	val isNight = LocalContext.current.resources.isNightMode
	val current = when {
		!isNight -> PreviewTheme.LIGHT
		isAmoled -> PreviewTheme.BLACK
		else -> PreviewTheme.DARK
	}
	Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		PreviewTheme.entries.forEach { theme ->
			ThemeCard(theme, manga, theme == current, Modifier.weight(1f))
		}
	}
}

@Composable
private fun ThemeCard(theme: PreviewTheme, manga: Manga?, isCurrent: Boolean, modifier: Modifier) {
	val context = LocalContext.current
	val configuration = LocalConfiguration.current
	val colors = remember(context, configuration, theme) { context.previewColors(configuration, theme) }
	val outline = MaterialTheme.colorScheme.onSurface
	val shape = RoundedCornerShape(32.dp)
	Column(
		modifier = modifier
			.clip(shape)
			.background(MaterialTheme.colorScheme.surfaceContainerLow)
			.then(if (isCurrent) Modifier.border(3.dp, outline, shape) else Modifier)
			.semantics(mergeDescendants = true) { selected = isCurrent }
			.padding(10.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.background(colors.ground, RoundedCornerShape(20.dp))
				.padding(10.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			val coverModifier = Modifier
				.fillMaxWidth()
				.aspectRatio(2f / 3f)
				.clip(RoundedCornerShape(14.dp))
			if (manga != null) {
				Cover(manga, manga.coverUrl, coverModifier)
			} else {
				Box(coverModifier.background(colors.surface))
			}
			Box(
				Modifier
					.fillMaxWidth(0.7f)
					.height(6.dp)
					.background(colors.text, CircleShape),
			)
			Box(
				Modifier
					.fillMaxWidth()
					.height(18.dp)
					.background(colors.action, CircleShape),
			)
		}
		Text(
			text = stringResource(theme.title),
			style = MaterialTheme.typography.labelLarge,
			textAlign = TextAlign.Center,
		)
	}
}

/** Reads the palette of a ground that is not the one of the screen. */
private fun Context.previewColors(configuration: Configuration, theme: PreviewTheme): PreviewColors {
	val changed = Configuration(configuration)
	val night = if (theme.isNight) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
	changed.uiMode = (changed.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
	val themed = createConfigurationContext(changed)
	fun color(id: Int) = Color(ContextCompat.getColor(themed, id))
	return PreviewColors(
		ground = if (theme == PreviewTheme.BLACK) color(R.color.background_amoled) else color(R.color.engawa_ground),
		surface = color(R.color.engawa_surface),
		text = color(R.color.engawa_text),
		action = color(R.color.engawa_primary),
	)
}
