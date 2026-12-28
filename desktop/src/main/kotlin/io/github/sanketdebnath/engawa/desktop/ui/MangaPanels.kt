package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.appUrl
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.unwrap
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.util.fileSizeText
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.link_copied
import io.github.sanketdebnath.engawa.details.ui.dialog.LibraryMatches
import io.github.sanketdebnath.engawa.details.ui.dialog.SharedManga
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.stats.ui.sheet.MangaStatsContent
import io.github.sanketdebnath.engawa.stats.ui.sheet.mangaStatsTitle
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_book_page
import io.github.sanketdebnath.engawa.ui.resources.ic_folder_file
import io.github.sanketdebnath.engawa.ui.resources.ic_web
import io.github.sanketdebnath.engawa.ui.resources.share
import io.github.sanketdebnath.engawa.ui.resources.sheet_more_on
import io.github.sanketdebnath.engawa.ui.resources.sheet_search_all_sources
import io.github.sanketdebnath.engawa.ui.resources.sheet_share_app
import io.github.sanketdebnath.engawa.ui.resources.sheet_share_files
import io.github.sanketdebnath.engawa.ui.resources.sheet_share_website
import io.github.sanketdebnath.engawa.ui.resources.text_file_sizes
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

/** Copies a link to the manga, or shows its files, which can be dragged from there to anywhere. */
@Composable
fun BoxScope.SharePanel(manga: Manga, library: Library, state: WindowState) {
	val model = screenViewModel(manga) { library.shareViewModel(manga) }
	val files by model.files.collectAsState()
	SidePanel(stringResource(Res.string.share), onClose = { state.panel = null }) {
		PanelContent {
			SharedManga(manga)
			Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(6.dp)) {
				var copied by remember { mutableStateOf<String?>(null) }
				val tile = Modifier.weight(1f).fillMaxHeight()
				@Composable
				fun LinkTile(title: StringResource, icon: DrawableResource, link: String) = ActionTile(
					title = stringResource(if (copied == link) DesktopRes.string.link_copied else title),
					icon = painterResource(icon),
					onClick = {
						copyText(link)
						copied = link
					},
					modifier = tile,
					isSelected = copied == link,
				)
				webAddress(manga.publicUrl)?.let {
					LinkTile(Res.string.sheet_share_website, Res.drawable.ic_web, it.toString())
				}
				LinkTile(Res.string.sheet_share_app, Res.drawable.ic_book_page, manga.appUrl)
				files?.let { saved ->
					val size = fileSizeText(saved.size, stringResource(Res.string.text_file_sizes))
					ActionTile(
						title = stringResource(Res.string.sheet_share_files, size),
						icon = painterResource(Res.drawable.ic_folder_file),
						onClick = { openFolder(saved.files.first()) },
						modifier = tile,
					)
				}
			}
		}
	}
}

/**
 * What the library has by the same author or of the same genre, and the way to more of it.
 *
 * @param filter finds the same on the website of [source]
 */
@Composable
fun BoxScope.MorePanel(
	title: String,
	kind: SearchKind,
	source: MangaSource,
	filter: MangaListFilter,
	library: Library,
	state: WindowState,
) {
	val model = screenViewModel(kind to title) { library.matchesViewModel(title, kind) }
	val matches by model.matches.collectAsState()
	SidePanel(title, onClose = { state.panel = null }) {
		PanelContent {
			LibraryMatches(matches, kind, source)
			(source.unwrap() as? ParserMangaSource)?.let { website ->
				PrimaryButton(
					stringResource(Res.string.sheet_more_on, website.displayTitle()),
					onClick = { state.openPage(Page.Source(website, filter)) },
					modifier = Modifier.fillMaxWidth(),
				)
			}
			TonalButton(
				stringResource(Res.string.sheet_search_all_sources),
				icon = null,
				onClick = { state.openPage(Page.Search(title, kind)) },
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
}

@Composable
fun BoxScope.MangaStatsPanel(manga: Manga, library: Library, state: WindowState) {
	val model = screenViewModel(manga) { library.mangaStatsViewModel(manga) }
	val stats by model.stats.collectAsState()
	SidePanel(mangaStatsTitle(stats), onClose = { state.panel = null }) {
		PanelContent { MangaStatsContent(stats, manga.title) }
	}
}

@Composable
private fun ColumnScope.PanelContent(content: @Composable ColumnScope.() -> Unit) = Column(
	Modifier
		.weight(1f)
		.verticalScroll(rememberScrollState())
		.padding(horizontal = PanelPadding),
	verticalArrangement = Arrangement.spacedBy(16.dp),
	content = content,
)
