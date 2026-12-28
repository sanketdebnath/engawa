package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.details.ui.DetailsState
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import io.github.sanketdebnath.engawa.details.ui.collectDetailsState
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.stats.ui.text
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources._continue
import io.github.sanketdebnath.engawa.ui.resources.deck_read_again
import io.github.sanketdebnath.engawa.ui.resources.deck_start_reading
import io.github.sanketdebnath.engawa.ui.resources.details_continue_chapter
import io.github.sanketdebnath.engawa.ui.resources.details_cover_of
import io.github.sanketdebnath.engawa.ui.resources.details_favorite
import io.github.sanketdebnath.engawa.ui.resources.details_kept_in
import io.github.sanketdebnath.engawa.ui.resources.details_progress
import io.github.sanketdebnath.engawa.ui.resources.details_progress_value
import io.github.sanketdebnath.engawa.ui.resources.details_rating_value
import io.github.sanketdebnath.engawa.ui.resources.details_time_left
import io.github.sanketdebnath.engawa.ui.resources.details_time_to_read
import io.github.sanketdebnath.engawa.ui.resources.ic_incognito
import io.github.sanketdebnath.engawa.ui.resources.ic_more_horiz
import io.github.sanketdebnath.engawa.ui.resources.incognito
import io.github.sanketdebnath.engawa.ui.resources.loading_
import io.github.sanketdebnath.engawa.ui.resources.more
import io.github.sanketdebnath.engawa.ui.resources.rating
import io.github.sanketdebnath.engawa.ui.resources.translation
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

private const val STARS = 5

private val PageTop = TitleBarHeight + 72.dp
private val BackdropHeight = 620.dp

/** Everything about one manga: its cover and what can be done with it at the left, its chapters and pages beside it. */
@Composable
fun DetailsScreen(page: Page.Details, library: Library, sources: Sources, state: WindowState) {
	val model = page.models.viewModel("details") { library.detailsViewModel(page.manga) }
	val details = collectDetailsState(model) ?: return
	val list = rememberLazyListState()
	LaunchedEffect(model, page.chapterQuery) { model.performChapterSearch(page.chapterQuery) }
	LaunchedEffect(model) {
		model.onMangaRemoved.collect { event ->
			event?.consume {
				val known = model.getMangaOrNull()
				state.goBack()
				// The source still has it. This page may have been opened from the file that is gone now, and
				// could not load itself again
				if (known?.isLocal == false) state.openPage(Page.Details(known))
			}
		}
	}
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val isWide = maxWidth >= RoomForPane
		Backdrop(details.details.toManga(), Modifier.height(BackdropHeight), Modifier.fadeBottom(start = 0.3f))
		Row(Modifier.fillMaxSize().padding(start = RailWidth + if (isWide) 40.dp else 24.dp)) {
			Column(
				Modifier
					.width(if (isWide) 330.dp else 220.dp)
					.fillMaxHeight()
					.verticalScroll(rememberScrollState())
					.padding(top = PageTop, bottom = 24.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp),
			) {
				CoverColumn(details, model, state, isWide)
			}
			Box(Modifier.fillMaxSize()) {
				val margins = PaddingValues(
					start = if (isWide) 54.dp else 28.dp,
					top = PageTop - 4.dp,
					end = if (isWide) 40.dp else 24.dp,
					bottom = 24.dp,
				)
				BoxWithConstraints {
					val tab = detailsTab(page, details, model, library, sources, state, maxWidth - if (isWide) 94.dp else 52.dp)
					LazyColumn(Modifier.fillMaxSize(), list, margins) {
						item(key = "header") { DetailsHeader(details, sources, state, isWide) }
						item(key = "tabs") { DetailsTabs(page, details, model, library) }
						tab()
					}
				}
				VerticalScrollbar(
					rememberScrollbarAdapter(list),
					Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(top = TitleBarHeight, bottom = 8.dp),
				)
			}
		}
		RoundButton(
			Icons.ArrowBack,
			stringResource(DesktopRes.string.back),
			{ state.goBack() },
			Modifier.padding(start = RailWidth).offset(x = if (isWide) 28.dp else 12.dp, y = TitleBarHeight + 12.dp),
		)
		Messages(model.onActionDone, model.onError, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
	}
}

/**
 * @param chapterId the chapter to open, or null to go on where the reader stopped
 * @param page null for the place in the history, if that is in the same chapter
 */
fun DetailsState.readerAt(chapterId: Long? = null, page: Int? = null, isIncognito: Boolean = false): ReaderState? {
	val manga = details.toManga()
	val stopped = history.history?.takeUnless { isFinished }
	val chapters = manga.chapters.orEmpty()
	val chapter = chapters.find { it.id == (chapterId ?: stopped?.chapterId) }
		?: details.chapters[selectedBranch]?.firstOrNull()
		?: return null
	return ReaderState(
		manga = manga,
		chapters = chapters.filter { it.branch == chapter.branch },
		startChapterId = chapter.id,
		startPage = page ?: stopped?.takeIf { it.chapterId == chapter.id }?.page ?: 0,
		isIncognito = isIncognito || history.isIncognitoMode,
	)
}

@Composable
private fun CoverColumn(details: DetailsState, model: DetailsViewModel, state: WindowState, isWide: Boolean) {
	val manga = details.details.toManga()
	val label = stringResource(Res.string.details_cover_of, manga.title)
	val coverUrl = details.details.coverUrl
	Cover(
		manga.copy(coverUrl = coverUrl),
		Modifier
			.fillMaxWidth()
			.aspectRatio(COVER_RATIO)
			.clip(RoundedCornerShape(40.dp))
			.clickable(enabled = coverUrl != null, role = Role.Image) {
				coverUrl?.let { state.openPage(Page.Cover(manga, it)) }
			}
			.semantics { contentDescription = label },
	)
	PrimaryButton(
		label = readLabel(details, hasRoom = isWide),
		onClick = { details.readerAt()?.let(state::read) },
		modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
		icon = if (details.history.isIncognitoMode) vectorResource(Res.drawable.ic_incognito) else Icons.Play,
		isEnabled = details.isReadEnabled,
	)
	Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
		val isKept = details.favouriteNames.isNotEmpty()
		QuickAction(
			icon = if (isKept) Icons.Heart else Icons.HeartOutline,
			title = stringResource(Res.string.details_favorite),
			corners = Corners.row(0, 2, 26.dp, 10.dp),
			modifier = Modifier.weight(1f),
		) { state.panel = Panel.KeepIn(listOf(manga)) }
		Box(Modifier.weight(1f)) {
			var isMenuOpen by remember { mutableStateOf(false) }
			var isDeleting by remember { mutableStateOf(false) }
			QuickAction(
				icon = vectorResource(Res.drawable.ic_more_horiz),
				title = stringResource(Res.string.more),
				corners = Corners.row(1, 2, 26.dp, 10.dp),
				modifier = Modifier.fillMaxWidth(),
			) { isMenuOpen = true }
			if (isMenuOpen) {
				EntryMenu(detailsEntries(details, model, state) { isDeleting = true }) { isMenuOpen = false }
			}
			if (isDeleting) {
				DeleteFilesDialog(details, onDismiss = { isDeleting = false }) {
					isDeleting = false
					model.deleteLocal()
				}
			}
		}
	}
	Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), Arrangement.spacedBy(6.dp)) { Facts(details) }
}

/** @param hasRoom whether the number of the chapter fits */
@Composable
private fun readLabel(details: DetailsState, hasRoom: Boolean): String {
	val number = details.currentChapter?.numberString()?.takeIf { hasRoom }
	return when {
		!details.isReadEnabled && details.isLoading -> stringResource(Res.string.loading_)
		details.history.isIncognitoMode -> stringResource(Res.string.incognito)
		details.isFinished -> stringResource(Res.string.deck_read_again)
		!details.history.canContinue -> stringResource(Res.string.deck_start_reading)
		number != null -> stringResource(Res.string.details_continue_chapter, number)
		else -> stringResource(Res.string._continue)
	}
}

@Composable
private fun QuickAction(icon: ImageVector, title: String, corners: Corners, modifier: Modifier, onClick: () -> Unit) =
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = MaterialTheme.colorScheme.surfaceContainerHighest,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = modifier,
	) {
		Column(
			Modifier.fillMaxWidth().height(64.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
		) {
			Icon(icon, contentDescription = null)
			Text(title, style = MaterialTheme.typography.labelSmall, maxLines = 1)
		}
	}

@Composable
private fun Facts(details: DetailsState) {
	val manga = details.details.toManga()
	val history = details.history
	Fact(stringResource(Res.string.details_kept_in), details.favouriteNames.joinToString())
	if (history.history != null && history.canContinue) {
		val percent = if (ReadingProgress.isCompleted(history.percent)) 100 else (history.percent * 100f).toInt()
		Fact(
			stringResource(Res.string.details_progress),
			stringResource(Res.string.details_progress_value, history.currentChapter + 1, history.totalChapters, percent),
		)
	}
	history.estimatedTime?.let { time ->
		val name = if (time.isContinue) Res.string.details_time_left else Res.string.details_time_to_read
		Fact(stringResource(name), time.text())
	}
	if (manga.hasRating) {
		Fact(
			stringResource(Res.string.rating),
			stringResource(Res.string.details_rating_value).format(manga.rating * STARS),
		)
	}
	details.details.getLocale()?.let { Fact(stringResource(Res.string.translation), it.getDisplayLanguage(it)) }
}
