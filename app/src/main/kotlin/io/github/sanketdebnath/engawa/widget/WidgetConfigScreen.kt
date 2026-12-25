package io.github.sanketdebnath.engawa.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.BottomActions
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.favourites.ui.categories.PlainCover
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen

/** How many covers the preview has room for. */
const val WIDGET_PREVIEW_COVERS = 4
private const val COVER_RATIO = 13f / 18f

/** Stands in for a home screen, whose picture an app may not read. */
private val HomeScreenColor = Color(0xFF34495E)

/**
 * The setup of a home screen widget: how it will look, what it shows, then its background.
 *
 * @param preview what the widget shows inside its background
 */
@Composable
fun WidgetConfigScreen(
	title: String,
	hasBackground: Boolean,
	onBackgroundChange: (Boolean) -> Unit,
	onBack: () -> Unit,
	onDone: () -> Unit,
	preview: @Composable () -> Unit,
	content: @Composable ColumnScope.() -> Unit = {},
) {
	SourceScreen(title = title, onBack = onBack) {
		Column(
			Modifier
				.align(Alignment.CenterHorizontally)
				.widthIn(max = 480.dp)
				.navigationBarsPadding(),
		) {
			Column(
				modifier = Modifier
					.weight(1f)
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 16.dp, vertical = 12.dp),
				verticalArrangement = Arrangement.spacedBy(22.dp),
			) {
				HomeScreen(hasBackground, preview)
				content()
				SwitchRow(
					title = stringResource(R.string.widget_background),
					isChecked = hasBackground,
					corners = Corners(26.dp),
					onChange = onBackgroundChange,
					support = stringResource(R.string.widget_background_summary),
				)
			}
			BottomActions {
				PrimaryButton(stringResource(R.string.done), onDone, Modifier.weight(1f))
			}
		}
	}
}

@Composable
private fun HomeScreen(hasBackground: Boolean, preview: @Composable () -> Unit) = Box(
	Modifier
		.fillMaxWidth()
		.background(HomeScreenColor, RoundedCornerShape(40.dp))
		.padding(18.dp),
) {
	Box(
		Modifier
			.fillMaxWidth()
			.background(
				if (hasBackground) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
				RoundedCornerShape(28.dp),
			)
			.padding(14.dp),
	) {
		val textColor = if (hasBackground) MaterialTheme.colorScheme.onSurface else Color.White
		CompositionLocalProvider(LocalContentColor provides textColor, content = preview)
	}
}

/** @param name what the widget writes above its covers, if anything */
@Composable
fun ShelfPreview(name: String?, covers: List<Cover>) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		if (name != null) {
			Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			val shape = Modifier
				.weight(1f)
				.aspectRatio(COVER_RATIO)
				.clip(RoundedCornerShape(14.dp))
			for (cover in covers.take(WIDGET_PREVIEW_COVERS)) {
				PlainCover(cover, shape)
			}
			repeat(WIDGET_PREVIEW_COVERS - covers.size) { Spacer(shape) }
		}
	}
}

/** @param title of the manga read last, or null when the widget shows only covers */
@Composable
fun RecentPreview(title: String?, cover: Cover) {
	val colors = MaterialTheme.colorScheme
	Row(
		horizontalArrangement = Arrangement.spacedBy(16.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		PlainCover(
			cover,
			Modifier
				.height(132.dp)
				.aspectRatio(COVER_RATIO)
				.clip(RoundedCornerShape(22.dp)),
		)
		if (title != null) {
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
				// Only a picture of the button, so it must not react
				Row(
					modifier = Modifier
						.background(colors.primary, CircleShape)
						.padding(start = 14.dp, end = 18.dp)
						.height(48.dp),
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Icon(painterResource(R.drawable.ic_appwidget_action), contentDescription = null, tint = colors.onPrimary)
					Text(stringResource(R.string._continue), color = colors.onPrimary, style = MaterialTheme.typography.labelLarge)
				}
			}
		}
	}
}
