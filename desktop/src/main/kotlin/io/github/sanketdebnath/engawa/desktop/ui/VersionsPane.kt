package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.read_it_from
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.library.ui.DeckBack
import io.github.sanketdebnath.engawa.search.ui.multi.MangaVersion
import io.github.sanketdebnath.engawa.search.ui.multi.MergedManga
import io.github.sanketdebnath.engawa.search.ui.multi.VersionRow
import io.github.sanketdebnath.engawa.ui.resources.deck_open_full
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/**
 * A manga that several sources have, and the choice between them.
 *
 * @param known what is known about the versions of the best match
 */
@Composable
fun VersionsPane(manga: MergedManga, known: List<MangaVersion>, content: PaneContent, state: WindowState) {
	val lead = manga.lead
	val ready = content.back as? DeckBack.Ready
	val details = ready?.details?.toManga() ?: lead.toMangaWithOverride()
	Surface(content.modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
		Column(
			Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
			verticalArrangement = Arrangement.spacedBy(18.dp),
		) {
			Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.Bottom) {
				Cover(details, Modifier.size(172.dp, 246.dp).clip(RoundedCornerShape(32.dp)))
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
					Text(
						details.title,
						style = MaterialTheme.typography.headlineMedium,
						maxLines = 4,
						overflow = TextOverflow.Ellipsis,
					)
					QuietLine(details.authors.joinToString())
					QuietLine(details.genreNames.take(3).joinToString())
				}
			}
			ready?.details?.description?.toString()?.takeIf { it.isNotBlank() }?.let {
				Text(
					it.replace('\n', ' '),
					style = MaterialTheme.typography.bodyLarge,
					maxLines = 3,
					overflow = TextOverflow.Ellipsis,
				)
			}
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				if (content.back is DeckBack.Failed) {
					QuietLine(failureText(content.back.error))
					PrimaryButton(stringResource(Res.string.try_again), content.onRetry, Modifier.fillMaxWidth())
				} else {
					PrimaryButton(
						label = readLabel(lead, content.progress),
						onClick = content.onRead,
						modifier = Modifier.fillMaxWidth(),
						icon = Icons.Play,
						isEnabled = ready?.chapters?.isNotEmpty() == true,
					)
				}
				TonalButton(
					stringResource(SharedRes.string.deck_open_full), icon = null,
					{ state.openPage(Page.Details(lead.manga)) },
					Modifier.fillMaxWidth(),
				)
			}
			SectionTitle(stringResource(Res.string.read_it_from))
			Versions(manga, known, state)
		}
		content.onClose?.let { onClose ->
			Box(Modifier.padding(12.dp), contentAlignment = Alignment.TopEnd) {
				RoundButton(Icons.Close, stringResource(Res.string.close), onClose)
			}
		}
	}
}

@Composable
private fun Versions(manga: MergedManga, known: List<MangaVersion>, state: WindowState) {
	val versions = manga.versions.map { item ->
		known.find { it.item.id == item.id } ?: MangaVersion(item, chapters = null, isRead = false)
	}
	val read = versions.find { it.isRead }
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		versions.forEachIndexed { index, version ->
			VersionRow(
				version,
				read,
				Corners.column(index, versions.size, 26.dp),
				color = MaterialTheme.colorScheme.surfaceContainerHigh,
			) {
				state.openPage(Page.Details(version.item.manga))
			}
		}
	}
}

@Composable
private fun QuietLine(text: String) {
	if (text.isEmpty()) return
	Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
}
