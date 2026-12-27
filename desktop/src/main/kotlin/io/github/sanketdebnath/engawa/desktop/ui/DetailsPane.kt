package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.sanketdebnath.engawa.desktop.LibraryManga
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.about
import io.github.sanketdebnath.engawa.desktop.resources.author
import io.github.sanketdebnath.engawa.desktop.resources.chapter_unnumbered
import io.github.sanketdebnath.engawa.desktop.resources.chapters
import io.github.sanketdebnath.engawa.desktop.resources.chapters_to_read
import io.github.sanketdebnath.engawa.desktop.resources.chapters_total
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.genres
import io.github.sanketdebnath.engawa.desktop.resources.add_favourite
import io.github.sanketdebnath.engawa.desktop.resources.last_read
import io.github.sanketdebnath.engawa.desktop.resources.loading_chapters
import io.github.sanketdebnath.engawa.desktop.resources.remove_favourite
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.desktop.resources.newest_first
import io.github.sanketdebnath.engawa.desktop.resources.no_chapters
import io.github.sanketdebnath.engawa.desktop.resources.oldest_first
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.desktop.resources.position_page
import io.github.sanketdebnath.engawa.desktop.resources.source
import org.jetbrains.compose.resources.stringResource
import org.jsoup.Jsoup
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** @param onClose given where the pane lies over the Deck */
@Composable
fun DetailsPane(
	item: LibraryManga,
	details: MangaDetails,
	onRead: (MangaChapter) -> Unit,
	onRetry: () -> Unit,
	onFavourite: (Boolean) -> Unit,
	onClose: (() -> Unit)?,
	modifier: Modifier = Modifier,
) {
	// A list of a website often leaves out the author and the genres
	val manga = if (details is MangaDetails.Ready) item.copy(manga = details.manga) else item
	var tab by remember { mutableIntStateOf(0) }
	Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
		Column(
			Modifier.padding(start = 24.dp, top = 28.dp, end = 24.dp),
			verticalArrangement = Arrangement.spacedBy(18.dp),
		) {
			PaneTitle(manga, onFavourite, onClose)
			Segments(
				labels = listOf(stringResource(Res.string.chapters), stringResource(Res.string.about)),
				selected = tab,
				onSelect = { tab = it },
			)
			if (tab == 0) {
				Chapters(manga, details, onRead, onRetry)
			} else {
				About(manga)
			}
		}
	}
}

@Composable
private fun Chapters(
	manga: LibraryManga,
	details: MangaDetails,
	onRead: (MangaChapter) -> Unit,
	onRetry: () -> Unit,
) {
	when (details) {
		MangaDetails.Loading -> QuietText(stringResource(Res.string.loading_chapters))
		is MangaDetails.Failed -> {
			QuietText(failureText(details.error))
			if (!details.error.needsBrowser()) {
				TonalButton(stringResource(Res.string.try_again), icon = null, onRetry)
			}
		}

		is MangaDetails.Ready -> if (details.chapters.isEmpty()) {
			QuietText(stringResource(Res.string.no_chapters))
		} else {
			val history = manga.history?.takeUnless { manga.isFinished }
			ChapterList(details.chapters, history?.chapterId, history?.page, onRead)
		}
	}
}

@Composable
private fun QuietText(text: String) = Text(
	text,
	color = MaterialTheme.colorScheme.onSurfaceVariant,
	style = MaterialTheme.typography.bodyLarge,
)

@Composable
private fun PaneTitle(manga: LibraryManga, onFavourite: (Boolean) -> Unit, onClose: (() -> Unit)?) {
	Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(
				manga.manga.title,
				style = MaterialTheme.typography.headlineMedium,
				maxLines = 3,
				overflow = TextOverflow.Ellipsis,
			)
			val facts = listOf(
				manga.manga.authors.joinToString(),
				manga.manga.tags.take(3).joinToString { it.title },
				manga.sourceName,
			)
			Text(
				facts.filter { it.isNotEmpty() }.joinToString(separator = ". ", postfix = "."),
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				style = MaterialTheme.typography.bodyLarge,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
			val description = remember(manga.manga.description) { plainText(manga.manga.description) }
			if (description.isNotEmpty()) {
				Text(
					description.replace('\n', ' '),
					style = MaterialTheme.typography.bodyLarge,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
		// The buttons are taller than the first line of the title, and their icons belong beside that line
		val raised = Modifier.offset(y = (-8).dp)
		RoundButton(
			icon = if (manga.isFavourite) Icons.Heart else Icons.HeartOutline,
			label = stringResource(if (manga.isFavourite) Res.string.remove_favourite else Res.string.add_favourite),
			onClick = { onFavourite(!manga.isFavourite) },
			modifier = raised,
		)
		onClose?.let { RoundButton(Icons.Close, stringResource(Res.string.close), it, raised) }
	}
}

private val LibraryManga.sourceName: String
	get() = (manga.source as? ParserMangaSource)?.title ?: manga.source.name

/**
 * @param currentId the chapter that is being read
 * @param page where the reader stopped in it
 */
@Composable
fun ChapterList(chapters: List<MangaChapter>, currentId: Long?, page: Int?, onRead: (MangaChapter) -> Unit) {
	var isNewestFirst by remember { mutableStateOf(false) }
	val shown = remember(chapters, isNewestFirst) { if (isNewestFirst) chapters.asReversed() else chapters }
	val current = chapters.indexOfFirst { it.id == currentId }
	Row(verticalAlignment = Alignment.CenterVertically) {
		val label = if (current >= 0) {
			stringResource(Res.string.chapters_to_read, chapters.size - current)
		} else {
			stringResource(Res.string.chapters_total, chapters.size)
		}
		Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
		RoundButton(
			icon = if (isNewestFirst) Icons.SortAscending else Icons.SortDescending,
			label = stringResource(if (isNewestFirst) Res.string.oldest_first else Res.string.newest_first),
			onClick = { isNewestFirst = !isNewestFirst },
		)
	}
	val list = rememberLazyListState()
	LaunchedEffect(isNewestFirst) { list.scrollToItem(if (isNewestFirst) 0 else current.coerceAtLeast(0)) }
	Box(Modifier.fillMaxSize()) {
		LazyColumn(
			state = list,
			contentPadding = PaddingValues(bottom = 24.dp),
			verticalArrangement = Arrangement.spacedBy(3.dp),
		) {
			itemsIndexed(shown, key = { _, chapter -> chapter.id }) { index, chapter ->
				ChapterRow(chapter, page.takeIf { chapter.id == currentId }, index, shown.size) { onRead(chapter) }
			}
		}
		VerticalScrollbar(
			rememberScrollbarAdapter(list),
			Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(bottom = 24.dp),
		)
	}
}

/** @param page where the reader stopped, for the current chapter only */
@Composable
private fun ChapterRow(chapter: MangaChapter, page: Int?, index: Int, count: Int, onRead: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	Row(
		Modifier
			.fillMaxWidth()
			.height(56.dp)
			.clip(joinedShape(index, count))
			.background(if (page != null) colors.surfaceContainerHighest else colors.surfaceContainerHigh)
			.clickable(role = Role.Button, onClick = onRead)
			.padding(horizontal = 18.dp),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		chapter.numberString()?.let {
			Text(it, Modifier.width(44.dp), style = MaterialTheme.typography.titleLarge, maxLines = 1)
		}
		Text(
			chapter.title ?: stringResource(Res.string.chapter_unnumbered),
			modifier = Modifier.weight(1f),
			style = MaterialTheme.typography.labelLarge,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
		if (page != null) {
			Text(stringResource(Res.string.position_page, page + 1), style = MaterialTheme.typography.labelMedium)
		} else if (chapter.uploadDate > 0) {
			Text(dayText(chapter.uploadDate), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
		}
	}
}

private fun dayText(time: Long): String {
	val day = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
	val pattern = if (day.year == LocalDate.now().year) "d MMM" else "d MMM yyyy"
	return DateTimeFormatter.ofPattern(pattern).format(day)
}

@Composable
private fun About(manga: LibraryManga) {
	val description = remember(manga.manga.description) { plainText(manga.manga.description) }
	Column(
		Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		SelectionContainer {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				if (description.isNotEmpty()) {
					Text(description, Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.bodyLarge)
				}
				Fact(stringResource(Res.string.author), manga.manga.authors.joinToString())
				Fact(stringResource(Res.string.genres), manga.manga.tags.joinToString { it.title })
				Fact(stringResource(Res.string.source), manga.sourceName)
				manga.history?.let { Fact(stringResource(Res.string.last_read), dayText(it.updatedAt)) }
			}
		}
		webAddress(manga.manga.publicUrl)?.let { address ->
			TonalButton(stringResource(Res.string.open_website), Icons.OpenExternal, onClick = { openWebsite(address) })
		}
	}
}

/** Websites describe their manga in HTML. */
internal fun plainText(html: String?): String {
	val body = Jsoup.parseBodyFragment(html.orEmpty()).body()
	body.select("p").after("\n\n")
	return body.wholeText().replace(Regex("\n{3,}"), "\n\n").trim()
}

@Composable
fun Fact(name: String, value: String) {
	if (value.isEmpty()) {
		return
	}
	Row {
		Text(
			name,
			modifier = Modifier.width(104.dp),
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			style = MaterialTheme.typography.bodyLarge,
		)
		Text(value, style = MaterialTheme.typography.labelMedium)
	}
}
