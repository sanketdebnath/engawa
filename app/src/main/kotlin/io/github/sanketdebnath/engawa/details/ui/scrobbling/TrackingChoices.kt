package io.github.sanketdebnath.engawa.details.ui.scrobbling

import android.text.SpannableStringBuilder
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.util.ext.isReplacement
import io.github.sanketdebnath.engawa.details.ui.withSafeLinks
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingStatus
import io.github.sanketdebnath.engawa.scrobbling.common.ui.selector.TrackerCover
import kotlin.math.roundToInt

private const val MAX_SCORE = 10
private const val SCORES_IN_ROW = 5
private const val MAX_FONT_SCALE_FOR_ONE_ROW = 1.3f
private const val DISABLED_ALPHA = 0.38f
private val ScoreGap = 3.dp
private val MinScoreWidth = 28.dp

/** Trackers keep the rating as a share of their own scale. Zero means that there is no score. */
fun Float.toScore(): Int = (this * MAX_SCORE).roundToInt().coerceIn(0, MAX_SCORE)

fun Int.toRating(): Float = this / MAX_SCORE.toFloat()

@Composable
fun TrackedEntry(info: ScrobblingInfo, onCoverClick: () -> Unit) {
	Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
		TrackerCover(
			url = info.coverUrl,
			title = info.title,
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

/** @param total chapters of the manga in the app, null when unknown or fewer than the website counts */
@Composable
fun TrackedChapter(chapter: Int, total: Int?, onChange: (Int) -> Unit) {
	Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		StepButton(
			icon = R.drawable.ic_minus,
			label = stringResource(R.string.tracking_chapter_less),
			isEnabled = chapter > 0,
			onClick = { onChange(chapter - 1) },
		)
		Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
			Text(
				text = chapter.toString(),
				style = MaterialTheme.typography.displaySmall.copy(
					fontSize = 76.sp,
					lineHeight = 78.sp,
					letterSpacing = (-0.03).em,
				),
			)
			Text(
				text = if (total != null) {
					pluralStringResource(R.plurals.tracking_of_chapters, total, total)
				} else {
					stringResource(R.string.sheet_track_chapter)
				},
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)
		}
		StepButton(
			icon = R.drawable.ic_add,
			label = stringResource(R.string.tracking_chapter_more),
			isEnabled = true,
			onClick = { onChange(chapter + 1) },
		)
	}
}

@Composable
private fun StepButton(@DrawableRes icon: Int, label: String, isEnabled: Boolean, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(36.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		isEnabled = isEnabled,
		modifier = Modifier.alpha(if (isEnabled) 1f else DISABLED_ALPHA),
	) {
		Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
			Icon(painterResource(icon), contentDescription = label)
		}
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
				val isSelected = item == status
				ChoiceChip(
					title = names[item.ordinal],
					isSelected = isSelected,
					onClick = { onChoose(item) },
					icon = if (isSelected) R.drawable.ic_check else 0,
				)
			}
		}
	}
}

/** One row of ten as long as the numbers have room, otherwise two rows of five. */
@Composable
fun ScoreChoice(score: Int, onChoose: (Int) -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(
			if (score > 0) {
				stringResource(R.string.sheet_track_score_value, score, MAX_SCORE)
			} else {
				stringResource(R.string.sheet_track_score)
			},
		)
		val isLargeText = LocalDensity.current.fontScale > MAX_FONT_SCALE_FOR_ONE_ROW
		BoxWithConstraints {
			val cellWidth = (maxWidth - ScoreGap * (MAX_SCORE - 1)) / MAX_SCORE
			val perRow = if (isLargeText || cellWidth < MinScoreWidth) SCORES_IN_ROW else MAX_SCORE
			Column(verticalArrangement = Arrangement.spacedBy(ScoreGap)) {
				for (row in (1..MAX_SCORE).chunked(perRow)) {
					Row(horizontalArrangement = Arrangement.spacedBy(ScoreGap)) {
						for (value in row) {
							ScoreButton(value, score, onChoose, Modifier.weight(1f))
						}
					}
				}
			}
		}
	}
}

@Composable
private fun ScoreButton(value: Int, score: Int, onChoose: (Int) -> Unit, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	val label = stringResource(R.string.sheet_track_score_choose, value)
	PressableSurface(
		// The chosen score is also the way to take it back
		onClick = { onChoose(if (value == score) 0 else value) },
		corners = Corners(if (value == score) 24.dp else 10.dp),
		color = if (value <= score) colors.onSurface else colors.surfaceContainerHigh,
		contentColor = if (value <= score) colors.surface else colors.onSurface,
		modifier = modifier.semantics {
			contentDescription = label
			selected = value == score
		},
	) {
		Box(Modifier.heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
			Text(value.toString(), style = MaterialTheme.typography.labelLarge)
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
