package io.github.sanketdebnath.engawa.settings.compose

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val COVER_RATIO = 0.69f

/** Covers that overlap a little. Those that do not fit are cut off at the edge. */
@Composable
fun CoverRow(manga: List<Manga>, coverWidth: Dp, ground: Color, modifier: Modifier = Modifier) {
	val shape = RoundedCornerShape(coverWidth * 0.3f)
	Row(
		modifier = modifier
			.fillMaxWidth()
			.clipToBounds()
			.wrapContentWidth(Alignment.Start, unbounded = true),
		horizontalArrangement = Arrangement.spacedBy(-coverWidth * 0.12f),
	) {
		manga.forEach {
			Cover(
				manga = it,
				coverUrl = it.coverUrl,
				modifier = Modifier
					.size(coverWidth, coverWidth / COVER_RATIO)
					.background(ground, shape)
					.padding(2.dp)
					.clip(shape),
			)
		}
	}
}

/** Shares of a whole. What the parts leave open is the ground of the bar. */
@Composable
fun ShareBar(parts: List<Pair<Float, Color>>, height: Dp, modifier: Modifier = Modifier) {
	val rest = 1f - parts.sumOf { it.first.toDouble() }.toFloat()
	Row(
		modifier
			.fillMaxWidth()
			.height(height)
			.clip(RoundedCornerShape(height / 2))
			.background(MaterialTheme.colorScheme.secondaryContainer),
	) {
		// A weight must be positive, which also leaves out the NaN of an empty disk
		(parts + (rest to Color.Transparent)).filter { it.first > 0f }.forEach { (share, color) ->
			Box(
				Modifier
					.weight(share)
					.fillMaxHeight()
					.background(color),
			)
		}
	}
}

/** For the middle of a sentence: "today at 09:10", "yesterday at 21:04" or "Dec 20 at 09:10". */
fun Context.formatDayAndTime(instant: Instant): String {
	val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
	val today = LocalDate.now()
	val time = DateFormat.getTimeFormat(this).format(instant.toEpochMilli())
	return when (date) {
		today -> getString(R.string.today_at, time)
		today.minusDays(1) -> getString(R.string.yesterday_at, time)
		else -> getString(
			R.string.date_at,
			DateUtils.formatDateTime(this, instant.toEpochMilli(), DateUtils.FORMAT_ABBREV_MONTH),
			time,
		)
	}
}
