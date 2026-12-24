package org.koitharu.kotatsu.details.ui.scrobbling

import android.text.SpannableStringBuilder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.util.ext.isReplacement
import org.koitharu.kotatsu.details.ui.withSafeLinks
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblingInfo
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblingStatus
import org.koitharu.kotatsu.scrobbling.common.ui.selector.TrackerCover
import kotlin.math.roundToInt

private const val MAX_SCORE = 10
private const val SCORES_IN_ROW = 5

/** Trackers keep the rating as a share of their own scale. Zero means that there is no score. */
fun Float.toScore(): Int = (this * MAX_SCORE).roundToInt().coerceIn(0, MAX_SCORE)

fun Int.toRating(): Float = this / MAX_SCORE.toFloat()

@Composable
fun TrackedEntry(info: ScrobblingInfo, onCoverClick: () -> Unit) {
	Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
		TrackerCover(
			url = info.coverUrl,
			modifier = Modifier
				.size(72.dp, 103.dp)
				.clip(RoundedCornerShape(18.dp))
				.clickable(
					onClickLabel = stringResource(R.string.sheet_track_cover),
					role = Role.Button,
					onClick = onCoverClick,
				),
		)
		Text(info.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
	}
}

@Composable
fun TrackedChapter(chapter: Int) {
	if (chapter <= 0) {
		return
	}
	Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
		Text(
			text = chapter.toString(),
			style = MaterialTheme.typography.displaySmall.copy(
				fontSize = 76.sp,
				lineHeight = 78.sp,
				letterSpacing = (-0.03).em,
			),
		)
		Text(
			text = stringResource(R.string.sheet_track_chapter),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
fun StatusChoice(status: ScrobblingStatus?, onChoose: (ScrobblingStatus) -> Unit) {
	val names = stringArrayResource(R.array.scrobbling_statuses)
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(R.string.deck_status))
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			for (item in ScrobblingStatus.entries) {
				ChoiceChip(names[item.ordinal], isSelected = item == status, onClick = { onChoose(item) })
			}
		}
	}
}

/** Ten narrow buttons in one row would be too small to hit, so there are two rows. */
@Composable
fun ScoreChoice(score: Int, onChoose: (Int) -> Unit) {
	val colors = MaterialTheme.colorScheme
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(
			if (score > 0) {
				stringResource(R.string.sheet_track_score_value, score, MAX_SCORE)
			} else {
				stringResource(R.string.sheet_track_score)
			},
		)
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			for (row in (1..MAX_SCORE).chunked(SCORES_IN_ROW)) {
				Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
					for (value in row) {
						val label = stringResource(R.string.sheet_track_score_choose, value)
						PressableSurface(
							// The chosen score is also the way to take it back
							onClick = { onChoose(if (value == score) 0 else value) },
							corners = Corners(if (value == score) 24.dp else 10.dp),
							color = if (value <= score) colors.onSurface else colors.surfaceContainerHigh,
							contentColor = if (value <= score) colors.surface else colors.onSurface,
							modifier = Modifier
								.weight(1f)
								.semantics {
									contentDescription = label
									selected = value == score
								},
						) {
							Box(Modifier.heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
								Text(value.toString(), style = MaterialTheme.typography.labelLarge)
							}
						}
					}
				}
			}
		}
	}
}

@Composable
fun TrackingActions(onSwitchClick: () -> Unit, onRemoveClick: () -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		ActionRow(
			title = stringResource(R.string.sheet_track_switch),
			corners = Corners.column(0, 2, 26.dp),
			onClick = onSwitchClick,
			support = stringResource(R.string.sheet_track_switch_hint),
		)
		ActionRow(
			title = stringResource(R.string.sheet_track_stop),
			corners = Corners.column(1, 2, 26.dp),
			onClick = onRemoveClick,
			support = stringResource(R.string.sheet_track_stop_hint),
		)
	}
}

/** The text comes from the website, so only its web links are kept from the formatting. */
@Composable
fun TrackedDescription(description: CharSequence?, onLinkClick: (String) -> Unit) {
	val text = description?.withoutPlaceholders()?.trim()?.withSafeLinks(onLinkClick)
	if (text.isNullOrEmpty()) {
		return
	}
	SelectionContainer {
		Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

/** Pictures leave placeholder characters behind. Deleting them in place keeps the links where they are. */
private fun CharSequence.withoutPlaceholders(): CharSequence = SpannableStringBuilder(this).also { text ->
	for (i in text.indices.reversed()) {
		if (text[i].isReplacement()) {
			text.delete(i, i + 1)
		}
	}
}
