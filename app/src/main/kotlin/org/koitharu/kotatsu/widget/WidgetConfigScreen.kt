package org.koitharu.kotatsu.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.BottomActions
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.favourites.domain.model.Cover
import org.koitharu.kotatsu.favourites.ui.categories.PlainCover
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen

/** How many covers the preview has room for. */
const val WIDGET_PREVIEW_COVERS = 4
private const val COVER_RATIO = 13f / 18f

/** Stands in for a home screen, whose picture an app may not read. */
private val HomeScreenColor = Color(0xFF34495E)

/**
 * The setup of a home screen widget: how it will look, what it shows, then its background.
 *
 * @param name what the widget writes above its covers, if anything
 */
@Composable
fun WidgetConfigScreen(
	title: String,
	name: String?,
	covers: List<Cover>,
	hasBackground: Boolean,
	onBackgroundChange: (Boolean) -> Unit,
	onBack: () -> Unit,
	onDone: () -> Unit,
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
				WidgetPreview(name, covers, hasBackground)
				content()
				SwitchRow(
					title = stringResource(R.string.widget_dark_background),
					isChecked = hasBackground,
					corners = Corners(26.dp),
					onChange = onBackgroundChange,
					support = stringResource(R.string.widget_dark_background_summary),
				)
			}
			BottomActions {
				PrimaryButton(stringResource(R.string.done), onDone, Modifier.weight(1f))
			}
		}
	}
}

@Composable
private fun WidgetPreview(name: String?,covers: List<Cover>, hasBackground: Boolean) = Box(
	Modifier
		.fillMaxWidth()
		.background(HomeScreenColor, RoundedCornerShape(40.dp))
		.padding(18.dp),
) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.background(
				if (hasBackground) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
				RoundedCornerShape(28.dp),
			)
			.padding(14.dp),
		verticalArrangement = Arrangement.spacedBy(10.dp),
	) {
		if (name != null) {
			val color = if (hasBackground) MaterialTheme.colorScheme.onSurface else Color.White
			Text(name, color = color, style = MaterialTheme.typography.titleSmall, maxLines = 1)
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
