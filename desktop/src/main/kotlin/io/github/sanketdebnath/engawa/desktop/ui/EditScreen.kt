package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.ui.compose.OnEvent
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.cover
import io.github.sanketdebnath.engawa.desktop.resources.picture_failed
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PagesViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbRows
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.settings.override.OverrideConfigViewModel
import io.github.sanketdebnath.engawa.settings.override.OverrideFields
import io.github.sanketdebnath.engawa.settings.override.OverrideListener
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.chapters_empty
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.loading_
import io.github.sanketdebnath.engawa.ui.resources.pick_manga_page
import io.github.sanketdebnath.engawa.ui.resources.pick_page_hint
import io.github.sanketdebnath.engawa.ui.resources.save
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_from_file
import io.github.sanketdebnath.engawa.ui.resources.sheet_edit_title
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okio.IOException
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

private const val PAGE_RATIO = 0.68f

private val PageMargins = PaddingValues(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp, end = 36.dp)

/** Lets the reader give a manga a name, a cover and a rating of their own. */
@Composable
fun EditScreen(page: Page.Edit, library: Library, state: WindowState) {
	val images = LocalCoverLoader.current
	val model = page.models.viewModel("edit") { library.overrideViewModel(page.manga, images) }
	val data by model.data.collectAsState()
	val isLoading by model.isLoading.collectAsState()
	var hasFailed by remember { mutableStateOf(false) }
	OnEvent(model.onSaved) {
		page.details.reload()
		state.goBack()
	}
	OnEvent(model.onError) { hasFailed = true }
	val fileTitle = stringResource(Res.string.sheet_edit_from_file)
	val listener = remember(model, state, fileTitle) {
		EditActions(page, model, state, fileTitle, onRetry = { hasFailed = false })
	}
	val (manga, override) = data ?: return
	val name = page.name ?: override.title.orEmpty()
	Column(Modifier.fillMaxSize().padding(PageMargins)) {
		PageHeader(stringResource(Res.string.sheet_edit_title), state)
		BoxWithConstraints {
			val isWide = maxWidth >= 900.dp
			Row(
				Modifier.verticalScroll(rememberScrollState()).padding(top = 28.dp, bottom = 24.dp),
				Arrangement.spacedBy(if (isWide) 48.dp else 28.dp),
			) {
				Cover(
					manga.copy(coverUrl = override.coverUrl.ifNullOrEmpty { manga.largeCoverUrl.ifNullOrEmpty { manga.coverUrl } }),
					Modifier
						.width(if (isWide) 360.dp else 220.dp)
						.aspectRatio(COVER_RATIO)
						.clip(RoundedCornerShape(40.dp)),
				)
				Column(Modifier.weight(1f, fill = false).widthIn(max = 480.dp)) {
					SectionTitle(stringResource(DesktopRes.string.cover), Modifier.padding(bottom = 12.dp))
					Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
						OverrideFields(
							manga = manga,
							override = override,
							name = name,
							isLoading = isLoading,
							errorMessage = stringResource(DesktopRes.string.picture_failed).takeIf { hasFailed },
							onNameChange = { page.name = it },
							listener = listener,
						)
						PrimaryButton(
							stringResource(Res.string.save),
							onClick = { listener.onSave(name) },
							modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
							isEnabled = !isLoading,
						)
					}
				}
			}
		}
	}
}

private class EditActions(
	private val page: Page.Edit,
	private val model: OverrideConfigViewModel,
	private val state: WindowState,
	private val fileTitle: String,
	private val onRetry: () -> Unit,
) : OverrideListener {

	override fun onBack() {
		state.goBack()
	}

	override fun onPickFile() {
		choosePicture(fileTitle)?.let { setCover(it.absolutePath) }
	}

	override fun onPickPage() = state.openPage(Page.PickPage(page.details, ::setCover))

	override fun onResetCover() = setCover(null)

	override fun onRatingChange(rating: ContentRating?) = model.updateContentRating(rating)

	override fun onSave(name: String) {
		onRetry()
		model.save(name.trim())
	}

	private fun setCover(url: String?) {
		onRetry()
		model.updateCover(url)
	}
}

/** All pages of a manga from its first chapter on, to take one as its cover. */
@Composable
fun PickPageScreen(page: Page.PickPage, library: Library, sources: Sources, state: WindowState) {
	val pages = page.models.viewModel("pages") { library.pagesViewModel() }
	val content by pages.thumbnails.collectAsState()
	val isLoading by pages.isLoading.collectAsState()
	val isInitFinished by pages.isInitFinished.collectAsState()
	val isLoadingDetails by page.details.isLoading.collectAsState()
	val details by page.details.mangaDetails.collectAsState()
	var hasFailed by remember { mutableStateOf(false) }
	val scope = rememberCoroutineScope()
	LaunchedEffect(page, pages) {
		val loaded = page.details.mangaDetails.filterNotNull().first { it.isLoaded || it.allChapters.isNotEmpty() }
		pages.updateState(PagesViewModel.State(loaded, readerState = null, branch = null))
	}
	fun pick(shown: ReaderPage) {
		scope.launch {
			try {
				page.onPick(sources.pageUrl(shown.toMangaPage()))
				state.goBack()
			} catch (_: IOException) {
				hasFailed = true
			}
		}
	}
	val rows = remember(content) { content.toThumbRows() }
	Column(Modifier.fillMaxSize().padding(PageMargins)) {
		PageHeader(stringResource(Res.string.pick_manga_page), state)
		val text = when {
			hasFailed -> stringResource(DesktopRes.string.picture_failed)
			rows.isNotEmpty() -> stringResource(Res.string.pick_page_hint)
			details?.isLoaded == true && details?.allChapters.isNullOrEmpty() -> stringResource(Res.string.chapters_empty)
			isLoading || isLoadingDetails || (details?.isLoaded == true && !isInitFinished) -> stringResource(Res.string.loading_)
			else -> stringResource(Res.string.deck_load_failed)
		}
		Text(
			text,
			Modifier.padding(top = 20.dp, bottom = 16.dp),
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			style = MaterialTheme.typography.bodyLarge,
		)
		LazyVerticalGrid(
			GridCells.Adaptive(190.dp),
			contentPadding = PaddingValues(bottom = 24.dp),
			horizontalArrangement = Arrangement.spacedBy(16.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			items(rows, key = { it.key }, span = { GridItemSpan(if (it is ThumbRow.Header) maxLineSpan else 1) }) { row ->
				when (row) {
					is ThumbRow.Header -> Text(
						row.header.text(),
						Modifier.padding(start = 4.dp).semantics { heading() },
						style = MaterialTheme.typography.titleSmall,
					)

					is ThumbRow.Page -> PageTile(
						row.thumbnail.page.toMangaPage(), row.thumbnail.number, isCurrent = false, sources,
						{ pick(row.thumbnail.page) }, Modifier.fillMaxWidth().aspectRatio(PAGE_RATIO), Alignment.BottomEnd,
					)

					is ThumbRow.Mark -> Unit
				}
			}
			if (rows.isNotEmpty()) {
				// A new last page is a new item, so each chapter asks for the next one once it is scrolled to
				item(key = "end ${rows.last().key}", span = { GridItemSpan(maxLineSpan) }) {
					LaunchedEffect(Unit) { pages.loadNextChapter() }
				}
			}
		}
	}
}
