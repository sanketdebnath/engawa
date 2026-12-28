package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga

/** The card of the manga that is about to be shared. */
@Composable
fun SharedManga(manga: Manga) {
	Surface(
		modifier = Modifier.fillMaxWidth(),
		shape = RoundedCornerShape(38.dp),
		color = manga.source.cardColor(),
		contentColor = Color.White,
	) {
		Row(
			modifier = Modifier.padding(18.dp),
			horizontalArrangement = Arrangement.spacedBy(18.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				manga = manga,
				coverUrl = manga.coverUrl,
				modifier = Modifier
					.size(110.dp, 158.dp)
					.clip(RoundedCornerShape(26.dp)),
			)
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(
					text = manga.title,
					style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, lineHeight = 27.sp),
					maxLines = 4,
					overflow = TextOverflow.Ellipsis,
				)
				if (manga.authors.isNotEmpty()) {
					Text(
						text = manga.authors.joinToString(),
						style = MaterialTheme.typography.bodyMedium,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
		}
	}
}
