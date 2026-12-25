package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.Cover

@Composable
internal fun BestMatchCard(
	manga: MergedManga,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) {
	val lead = manga.lead
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.clip(DeckCardShape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(R.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics { selected = isSelected }
			.then(
				if (isSelected) {
					Modifier.border(4.dp, MaterialTheme.colorScheme.onSurface, DeckCardShape)
				} else {
					Modifier
				},
			),
		shape = DeckCardShape,
		color = lead.source.cardColor(),
		contentColor = Color.White,
	) {
		Row(
			modifier = Modifier.padding(18.dp),
			horizontalArrangement = Arrangement.spacedBy(18.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				item = lead,
				modifier = Modifier
					.size(132.dp, 189.dp)
					.clip(RoundedCornerShape(28.dp)),
				showTitleOnError = false,
			)
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(
					text = lead.title,
					style = MaterialTheme.typography.titleLarge,
					maxLines = 4,
					overflow = TextOverflow.Ellipsis,
				)
				val authors = manga.versions.firstNotNullOfOrNull { version ->
					version.manga.authors.takeIf { it.isNotEmpty() }
				}
				if (authors != null) {
					Text(
						text = authors.joinToString(),
						style = MaterialTheme.typography.bodyMedium,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
				Text(
					text = stringResource(
						R.string.search_found_at,
						if (manga.versions.size > 1) {
							sourceCount(manga)
						} else {
							lead.source.getTitle(LocalContext.current)
						},
					),
					style = MaterialTheme.typography.bodyMedium,
				)
			}
		}
	}
}

@Composable
internal fun sourceCount(manga: MergedManga): String =
	pluralStringResource(R.plurals.search_source_count, manga.versions.size, manga.versions.size)

/** @param read the version the reader already follows, which the others are compared with */
@Composable
internal fun VersionRow(version: MangaVersion, read: MangaVersion?, corners: Corners, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val source = version.item.source
	ActionRow(
		title = source.getTitle(LocalContext.current),
		corners = corners,
		onClick = onClick,
		support = version.chapters?.let { pluralStringResource(R.plurals.chapters, it, it) },
		color = if (version.isRead) colors.secondaryContainer else colors.surfaceContainerLow,
		leading = { SourceMark(source, 48.dp) },
		trailing = {
			val note = versionNote(version, read)
			if (note != null) {
				Text(
					text = note,
					modifier = Modifier.widthIn(max = 140.dp),
					style = MaterialTheme.typography.labelMedium,
					textAlign = TextAlign.End,
				)
			}
		},
	)
}

/** Nothing is said about versions whose number of chapters is not known. */
@Composable
private fun versionNote(version: MangaVersion, read: MangaVersion?): String? {
	if (version.isRead) {
		return stringResource(R.string.search_read_here)
	}
	val chapters = version.chapters ?: return null
	val difference = chapters - (read?.chapters ?: return null)
	return when {
		difference == 0 -> stringResource(R.string.search_same_chapters)
		difference > 0 -> pluralStringResource(R.plurals.search_more_chapters, difference, difference)
		else -> pluralStringResource(R.plurals.search_fewer_chapters, -difference, -difference)
	}
}
