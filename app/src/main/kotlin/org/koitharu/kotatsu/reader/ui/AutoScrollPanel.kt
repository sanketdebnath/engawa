package org.koitharu.kotatsu.reader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.GlassSurface
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import kotlin.math.cbrt

internal const val MIN_AUTO_SCROLL_SPEED = 0.000001f
private const val MAX_AUTO_SCROLL_SPEED = 0.97f
private const val MILLIS_IN_SECOND = 1_000f

/** Slow speeds need finer steps than fast ones, so the slider moves along a cube root. */
internal fun autoScrollPosition(speed: Float): Float =
	cbrt(speed.coerceIn(MIN_AUTO_SCROLL_SPEED, MAX_AUTO_SCROLL_SPEED))

internal fun autoScrollSpeed(position: Float): Float =
	(position * position * position).coerceIn(MIN_AUTO_SCROLL_SPEED, MAX_AUTO_SCROLL_SPEED)

/** @param isPaged false for a strip, which moves all the time instead of turning a page every few seconds */
@Composable
fun AutoScrollPanel(
	settings: AppSettings,
	isActive: Boolean,
	isPaged: Boolean,
	onActiveChange: (Boolean) -> Unit,
	onClose: () -> Unit,
	modifier: Modifier = Modifier,
) {
	var position by remember { mutableFloatStateOf(autoScrollPosition(settings.readerAutoscrollSpeed)) }
	var isButtonShown by remember { mutableStateOf(settings.isReaderAutoscrollFabVisible) }
	val speed = autoScrollSpeed(position)
	val speedText = if (isPaged) {
		stringResource(R.string.reader_scroll_seconds, pageSwitchDelayAt(speed) / MILLIS_IN_SECOND)
	} else {
		stringResource(R.string.speed_value, 0.1f + speed / MAX_AUTO_SCROLL_SPEED * 10f)
	}
	GlassSurface(RoundedCornerShape(34.dp), modifier) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.verticalScroll(rememberScrollState())
				.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					text = stringResource(R.string.automatic_scroll),
					modifier = Modifier
						.weight(1f)
						.semantics { heading() },
					style = MaterialTheme.typography.titleMedium,
				)
				ReaderButton(R.drawable.ic_close, stringResource(R.string.close), onClose)
			}
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				InkSlider(
					value = position,
					range = autoScrollPosition(MIN_AUTO_SCROLL_SPEED)..autoScrollPosition(MAX_AUTO_SCROLL_SPEED),
					label = stringResource(R.string.speed),
					valueText = speedText,
					onChange = {
						position = it
						settings.readerAutoscrollSpeed = autoScrollSpeed(it)
					},
					modifier = Modifier.weight(1f),
				)
				Text(
					text = speedText,
					modifier = Modifier.widthIn(min = 44.dp),
					style = MaterialTheme.typography.labelLarge,
					textAlign = TextAlign.End,
				)
			}
			SwitchRow(
				title = stringResource(R.string.show_floating_control_button),
				isChecked = isButtonShown,
				corners = Corners(26.dp),
				onChange = {
					isButtonShown = it
					settings.isReaderAutoscrollFabVisible = it
				},
				color = MaterialTheme.colorScheme.surfaceContainerLow,
			)
			PrimaryButton(
				title = stringResource(if (isActive) R.string.pause else R.string.reader_scroll_start),
				onClick = { onActiveChange(!isActive) },
				modifier = Modifier.fillMaxWidth(),
				icon = if (isActive) R.drawable.ic_action_pause else R.drawable.ic_play,
			)
		}
	}
}
