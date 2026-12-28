package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.desktop.DetailsTab
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.SourceList
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.newest_first
import io.github.sanketdebnath.engawa.desktop.resources.oldest_first
import io.github.sanketdebnath.engawa.desktop.resources.on_source
import io.github.sanketdebnath.engawa.details.ui.DetailsState
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import io.github.sanketdebnath.engawa.details.ui.TagChips
import io.github.sanketdebnath.engawa.details.ui.toChapterGroups
import io.github.sanketdebnath.engawa.library.ui.InkSlider
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.bookmarks
import io.github.sanketdebnath.engawa.ui.resources.chapters
import io.github.sanketdebnath.engawa.ui.resources.deck_hide_read
import io.github.sanketdebnath.engawa.ui.resources.deck_show_read
import io.github.sanketdebnath.engawa.ui.resources.details_chapter_options
import io.github.sanketdebnath.engawa.ui.resources.details_find_chapter
import io.github.sanketdebnath.engawa.ui.resources.details_on_device_only
import io.github.sanketdebnath.engawa.ui.resources.details_other_names
import io.github.sanketdebnath.engawa.ui.resources.details_related
import io.github.sanketdebnath.engawa.ui.resources.details_show_less
import io.github.sanketdebnath.engawa.ui.resources.details_show_more
import io.github.sanketdebnath.engawa.ui.resources.details_translation_count
import io.github.sanketdebnath.engawa.ui.resources.grid_size
import io.github.sanketdebnath.engawa.ui.resources.ic_current_chapter
import io.github.sanketdebnath.engawa.ui.resources.ic_eye
import io.github.sanketdebnath.engawa.ui.resources.ic_eye_off
import io.github.sanketdebnath.engawa.ui.resources.ic_language
import io.github.sanketdebnath.engawa.ui.resources.ic_size_large
import io.github.sanketdebnath.engawa.ui.resources.ic_storage
import io.github.sanketdebnath.engawa.ui.resources.no_description
import io.github.sanketdebnath.engawa.ui.resources.pages
import io.github.sanketdebnath.engawa.ui.resources.percent_string_pattern
import io.github.sanketdebnath.engawa.ui.resources.system_default
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import kotlin.math.roundToInt
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

private const val COLLAPSED_LINES = 2
private val TabsWidth = 560.dp
private val PageSizes = 50f..150f
private const val PAGE_SIZE_STEPS = 9

/** The title with everything that describes the manga. */
@Composable
fun DetailsHeader(details: DetailsState, sources: Sources, state: WindowState, isWide: Boolean) {
	val style = MaterialTheme.typography.headlineLarge
	val manga = details.details.toManga()
	Column {
		SelectionContainer {
			Text(
				manga.title,
				Modifier.semantics { heading() },
				style = if (isWide) style.copy(fontSize = 46.sp, lineHeight = 52.sp, letterSpacing = (-0.03).em) else style,
				maxLines = 3,
				overflow = TextOverflow.Ellipsis,
			)
		}
		Origin(details, sources, state)
		if (details.tags.isNotEmpty()) {
			Box(Modifier.padding(top = 16.dp)) {
				TagChips(details.tags) { chip -> (chip.data as? MangaTag)?.let { state.panel = Panel.Genre(it) } }
			}
		}
		Description(details)
	}
}

/** Who made it, where it comes from and how far it is. */
@Composable
private fun Origin(details: DetailsState, sources: Sources, state: WindowState) {
	val manga = details.details.toManga()
	val total = details.history.totalChapters
	val source = manga.source
	val facts = listOfNotNull(
		if (total > 0) pluralStringResource(Res.plurals.chapters, total, total) else null,
		manga.state?.let { stringResource(it.titleRes) },
		manga.contentRating?.takeIf { it != ContentRating.SAFE }?.let { stringResource(it.titleRes) },
	)
	val onSource = stringResource(DesktopRes.string.on_source, source.displayTitle())
	val styles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
	val muted = SpanStyle(MaterialTheme.colorScheme.onSurfaceVariant)
	val text = buildAnnotatedString {
		for (author in manga.authors.filter { it.isNotBlank() }) {
			withLink(LinkAnnotation.Clickable(author, styles) { state.panel = Panel.Author(author, source) }) {
				append(author)
			}
			append(", ")
		}
		if (source is ParserMangaSource) {
			withLink(LinkAnnotation.Clickable("source", styles) { state.openSource(SourceList(source, sources)) }) {
				append(onSource)
			}
		} else {
			append(onSource)
		}
		pushStyle(muted)
		for (fact in facts) append(", $fact")
		pop()
	}
	Text(
		text,
		Modifier.padding(top = 6.dp),
		style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
	)
}

/** Two lines of it, or all with the other names of the manga. */
@Composable
private fun Description(details: DetailsState) {
	var isExpanded by remember { mutableStateOf(false) }
	var isCut by remember { mutableStateOf(false) }
	val text = details.details.description?.toString().orEmpty().ifBlank { stringResource(Res.string.no_description) }
	val names = details.details.toManga().altTitles.joinToString()
	val hasMore = isExpanded || isCut || names.isNotEmpty()
	Row(Modifier.padding(top = 14.dp).widthIn(max = 720.dp)) {
		val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 25.sp)
		if (isExpanded) {
			SelectionContainer(Modifier.weight(1f)) {
				Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
					Text(text, style = style)
					Fact(stringResource(Res.string.details_other_names), names)
				}
			}
		} else {
			Text(
				text.replace('\n', ' '),
				Modifier
					.weight(1f)
					.clickable(hasMore, stringResource(Res.string.details_show_more)) { isExpanded = true },
				style = style,
				maxLines = COLLAPSED_LINES,
				overflow = TextOverflow.Ellipsis,
				onTextLayout = { isCut = it.hasVisualOverflow },
			)
		}
		if (hasMore) {
			RoundButton(
				if (isExpanded) Icons.ExpandLess else Icons.ExpandMore,
				stringResource(if (isExpanded) Res.string.details_show_less else Res.string.details_show_more),
				onClick = { isExpanded = !isExpanded },
			)
		}
	}
}

private val DetailsTab.title: StringResource
	get() = when (this) {
		DetailsTab.CHAPTERS -> Res.string.chapters
		DetailsTab.PAGES -> Res.string.pages
		DetailsTab.BOOKMARKS -> Res.string.bookmarks
		DetailsTab.RELATED -> Res.string.details_related
	}

/** The tabs, with what the open one can do at the right. */
@Composable
fun DetailsTabs(page: Page.Details, details: DetailsState, model: DetailsViewModel, library: Library) {
	val tabs = DetailsTab.entries.filter { it != DetailsTab.RELATED || details.related.isNotEmpty() || it == page.tab }
	Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 14.dp), Arrangement.spacedBy(4.dp)) {
		Box(Modifier.weight(1f)) {
			Segments(
				labels = tabs.map { stringResource(it.title) },
				selected = tabs.indexOf(page.tab),
				onSelect = { page.tab = tabs[it] },
				modifier = Modifier.widthIn(max = TabsWidth),
			)
		}
		when (page.tab) {
			DetailsTab.CHAPTERS -> ChapterTools(page, details, model)
			DetailsTab.PAGES -> PageSizeButton(library)
			DetailsTab.BOOKMARKS, DetailsTab.RELATED -> Unit
		}
	}
}

@Composable
private fun ChapterTools(page: Page.Details, details: DetailsState, model: DetailsViewModel) {
	RoundButton(
		Icons.Search,
		stringResource(Res.string.details_find_chapter),
		onClick = { page.chapterQuery = if (page.chapterQuery == null) "" else null },
		isOn = page.chapterQuery != null,
	)
	RoundButton(
		if (details.isReversed) Icons.SortAscending else Icons.SortDescending,
		stringResource(if (details.isReversed) DesktopRes.string.oldest_first else DesktopRes.string.newest_first),
		onClick = { model.setChaptersReversed(!details.isReversed) },
	)
	val groups = remember(details.chapters, details.isFinished) { details.chapters.toChapterGroups(details.isFinished) }
	if (groups.read.isNotEmpty() && groups.unread.isNotEmpty()) {
		val count = groups.read.size
		RoundButton(
			vectorResource(if (page.isReadShown) Res.drawable.ic_eye else Res.drawable.ic_eye_off),
			pluralStringResource(
				if (page.isReadShown) Res.plurals.deck_hide_read else Res.plurals.deck_show_read,
				count,
				count,
			),
			onClick = { page.isReadShown = !page.isReadShown },
		)
	}
	val options = chapterOptions(details, model)
	if (options.isNotEmpty()) {
		var isOpen by remember { mutableStateOf(false) }
		Box {
			RoundButton(
				Icons.Tune,
				stringResource(Res.string.details_chapter_options),
				onClick = { isOpen = true },
				isOn = details.isDownloadedOnly,
			)
			LibraryMenu(options, isOpen) { isOpen = false }
		}
	}
}

/** The translations, if there are several, and whether only stored chapters are shown. */
@Composable
private fun chapterOptions(details: DetailsState, model: DetailsViewModel): List<LibraryMenuItem> {
	val branches = details.branches.takeIf { it.size > 1 }.orEmpty().map { branch ->
		val name = branch.name ?: stringResource(Res.string.system_default)
		LibraryMenuItem(
			title = stringResource(Res.string.details_translation_count, name, branch.count),
			icon = if (branch.isCurrent) Res.drawable.ic_current_chapter else Res.drawable.ic_language,
			isSelected = branch.isSelected,
		) { model.setSelectedBranch(branch.name) }
	}
	val storedOnly = LibraryMenuItem(
		title = stringResource(Res.string.details_on_device_only),
		icon = Res.drawable.ic_storage,
		isSelected = details.isDownloadedOnly,
	) { model.isDownloadedOnly.value = !details.isDownloadedOnly }
	return branches + listOfNotNull(storedOnly.takeIf { details.details.local != null })
}

@Composable
private fun PageSizeButton(library: Library) {
	var isOpen by remember { mutableStateOf(false) }
	val label = stringResource(Res.string.grid_size)
	Box {
		RoundButton(vectorResource(Res.drawable.ic_size_large), label, onClick = { isOpen = true }, isOn = isOpen)
		if (isOpen) {
			var size by remember { mutableStateOf(library.pageSize.toFloat()) }
			SmallPanel(onDismiss = { isOpen = false }, width = 344.dp) {
				InkSlider(
					value = size.coerceIn(PageSizes),
					range = PageSizes,
					label = label,
					valueText = stringResource(Res.string.percent_string_pattern, size.roundToInt().toString()),
					onChange = {
						size = it
						library.pageSize = it.roundToInt()
					},
					steps = PAGE_SIZE_STEPS,
				)
			}
		}
	}
}
