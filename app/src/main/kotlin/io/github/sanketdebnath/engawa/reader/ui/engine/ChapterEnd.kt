package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getLocalizedTitle
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.CoverBackdrop
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter

/** A chapter that was read to its end, and the one after it. */
data class ChapterEnd(
	val finished: MangaChapter,
	val finishedIndex: Int,
	val next: MangaChapter?,
	/** 0 while the next chapter is not loaded. */
	val nextPages: Int,
	val isNextOnDevice: Boolean = false,
	/** What the next chapter takes at the usual pace, 0 when that is not known. */
	val nextMinutes: Int = 0,
	val manga: Manga? = null,
)

internal fun findChapterEnd(
	chapters: Map<String?, List<MangaChapter>>,
	finishedId: Long,
	pagesOf: (Long) -> Int,
): ChapterEnd? {
	for (branch in chapters.values) {
		val index = branch.indexOfFirst { it.id == finishedId }
		if (index >= 0) {
			val next = branch.getOrNull(index + 1)
			return ChapterEnd(branch[index], index, next, next?.let { pagesOf(it.id) } ?: 0)
		}
	}
	return null
}

@Composable
internal fun ChapterEndCard(
	info: ChapterEnd,
	environment: PageEnvironment,
	onNext: () -> Unit,
	onLeave: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val resources = LocalResources.current
	Surface(modifier, color = MaterialTheme.colorScheme.surface) {
		Box(contentAlignment = Alignment.Center) {
			CoverBackdrop(info.manga, info.manga?.coverUrl, Modifier.matchParentSize())
			Column(
				modifier = Modifier
					.verticalScroll(rememberScrollState())
					.padding(24.dp)
					.widthIn(max = 480.dp),
				verticalArrangement = Arrangement.spacedBy(14.dp),
			) {
				Text(
					text = stringResource(
						R.string.reader_chapter_finished,
						info.finished.getLocalizedTitle(resources, info.finishedIndex),
					),
					style = MaterialTheme.typography.bodyLarge,
				)
				Text(
					text = if (info.next == null) {
						stringResource(R.string.reader_no_next_chapter)
					} else {
						stringResource(
							R.string.reader_next_chapter,
							info.next.getLocalizedTitle(resources, info.finishedIndex + 1),
						)
					},
					modifier = Modifier.semantics { heading() },
					style = MaterialTheme.typography.headlineSmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
				)
				val facts = nextFacts(info)
				if (facts.isNotEmpty()) {
					Text(
						text = facts.joinToString(),
						style = MaterialTheme.typography.bodyLarge,
						// The muted colour is too faint over a light cover
						color = MaterialTheme.colorScheme.onSurface,
					)
				}
				Column(
					modifier = with(environment.controls) { Modifier.floatingBar() }.padding(top = 10.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					if (info.next != null) {
						PrimaryButton(
							title = info.next.numberString()
								?.let { stringResource(R.string.reader_read_chapter, it) }
								?: stringResource(R.string.reader_read_next),
							onClick = onNext,
							modifier = Modifier.fillMaxWidth(),
							icon = R.drawable.ic_play,
						)
					}
					TonalButton(
						title = stringResource(R.string.reader_leave),
						onClick = onLeave,
						modifier = Modifier.fillMaxWidth(),
					)
				}
			}
		}
	}
}

@Composable
private fun nextFacts(info: ChapterEnd): List<String> = listOfNotNull(
	info.nextPages.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.reader_pages, it, it) },
	info.nextMinutes.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.reader_about_minutes, it, it) },
	if (info.isNextOnDevice) stringResource(R.string.reader_on_device) else null,
)
