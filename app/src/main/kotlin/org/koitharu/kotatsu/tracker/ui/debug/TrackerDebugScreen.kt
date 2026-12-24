package org.koitharu.kotatsu.tracker.ui.debug

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.RowTitleStyle
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.library.ui.EmptyDeck
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen
import org.koitharu.kotatsu.tracker.data.TrackEntity

/** @param items null while the log is being read */
@Composable
internal fun TrackerDebugScreen(
	items: List<TrackDebugItem>?,
	onBack: () -> Unit,
	onClick: (TrackDebugItem) -> Unit,
) {
	val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
	SourceScreen(title = stringResource(R.string.tracker_debug_info), onBack = onBack) {
		when {
			items == null -> LoadingMark(Modifier.fillMaxSize())

			items.isEmpty() -> EmptyDeck(
				state = EmptyState(
					icon = R.drawable.ic_search,
					textPrimary = R.string.tracker_log_empty,
					textSecondary = 0,
					actionStringRes = 0,
				),
				firstCoverAction = null,
				onAction = {},
			)

			else -> LazyColumn(
				modifier = Modifier.fillMaxSize(),
				contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = bottomInset + 16.dp),
				verticalArrangement = Arrangement.spacedBy(3.dp),
			) {
				itemsIndexed(items, key = { _, item -> item.manga.id }) { index, item ->
					TrackRow(item, Corners.column(index, items.size, 26.dp)) { onClick(item) }
				}
			}
		}
	}
}

@Composable
private fun TrackRow(item: TrackDebugItem, corners: Corners, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(10.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				manga = item.manga,
				coverUrl = item.manga.coverUrl,
				modifier = Modifier
					.size(44.dp, 62.dp)
					.clip(RoundedCornerShape(14.dp)),
			)
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					if (item.newChapters > 0) {
						Icon(
							painter = painterResource(R.drawable.ic_new),
							contentDescription = stringResource(R.string.new_chapters),
							modifier = Modifier.size(18.dp),
						)
					}
					Text(
						text = item.manga.title,
						style = RowTitleStyle,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
				}
				TrackSummary(item)
			}
		}
	}
}

@Composable
private fun TrackSummary(item: TrackDebugItem) {
	val context = LocalContext.current
	val time = item.lastCheckTime?.let {
		DateUtils.getRelativeDateTimeString(
			context,
			it.toEpochMilli(),
			DateUtils.MINUTE_IN_MILLIS,
			DateUtils.WEEK_IN_MILLIS,
			0,
		).toString()
	} ?: stringResource(R.string.never)
	val error = if (item.lastResult == TrackEntity.RESULT_FAILED) {
		item.lastError ?: stringResource(R.string.error)
	} else {
		null
	}
	val errorStyle = SpanStyle(color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
	Text(
		text = buildAnnotatedString {
			append(time)
			if (error != null) {
				append(" - ")
				withStyle(errorStyle) { append(error) }
			}
		},
		style = MaterialTheme.typography.bodyMedium,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}
