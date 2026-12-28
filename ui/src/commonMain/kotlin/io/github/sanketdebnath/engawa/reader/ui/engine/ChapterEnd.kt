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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.CoverBackdrop
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_play
import io.github.sanketdebnath.engawa.ui.resources.reader_about_minutes
import io.github.sanketdebnath.engawa.ui.resources.reader_chapter_finished
import io.github.sanketdebnath.engawa.ui.resources.reader_leave
import io.github.sanketdebnath.engawa.ui.resources.reader_next_chapter
import io.github.sanketdebnath.engawa.ui.resources.reader_no_next_chapter
import io.github.sanketdebnath.engawa.ui.resources.reader_on_device
import io.github.sanketdebnath.engawa.ui.resources.reader_pages
import io.github.sanketdebnath.engawa.ui.resources.reader_read_chapter
import io.github.sanketdebnath.engawa.ui.resources.reader_read_next
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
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

fun findChapterEnd(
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
						Res.string.reader_chapter_finished,
						info.finished.displayTitle(info.finishedIndex),
					),
					style = MaterialTheme.typography.bodyLarge,
				)
				Text(
					text = if (info.next == null) {
						stringResource(Res.string.reader_no_next_chapter)
					} else {
						stringResource(Res.string.reader_next_chapter, info.next.displayTitle(info.finishedIndex + 1))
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
								?.let { stringResource(Res.string.reader_read_chapter, it) }
								?: stringResource(Res.string.reader_read_next),
							onClick = onNext,
							modifier = Modifier.fillMaxWidth(),
							icon = painterResource(Res.drawable.ic_play),
						)
					}
					TonalButton(
						title = stringResource(Res.string.reader_leave),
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
	info.nextPages.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.reader_pages, it, it) },
	info.nextMinutes.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.reader_about_minutes, it, it) },
	if (info.isNextOnDevice) stringResource(Res.string.reader_on_device) else null,
)
