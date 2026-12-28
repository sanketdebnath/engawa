package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.cancelText
import io.github.sanketdebnath.engawa.core.util.fileSizeText
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.details.ui.DetailsState
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.categories
import io.github.sanketdebnath.engawa.ui.resources.delete_frees_chapters
import io.github.sanketdebnath.engawa.ui.resources.delete_frees_forever
import io.github.sanketdebnath.engawa.ui.resources.details_delete_files
import io.github.sanketdebnath.engawa.ui.resources.details_files
import io.github.sanketdebnath.engawa.ui.resources.details_forget
import io.github.sanketdebnath.engawa.ui.resources.details_more_like_this
import io.github.sanketdebnath.engawa.ui.resources.details_move_source
import io.github.sanketdebnath.engawa.ui.resources.details_read_incognito
import io.github.sanketdebnath.engawa.ui.resources.details_same_title
import io.github.sanketdebnath.engawa.ui.resources.details_website
import io.github.sanketdebnath.engawa.ui.resources.edit
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import io.github.sanketdebnath.engawa.ui.resources.ic_folder_file
import io.github.sanketdebnath.engawa.ui.resources.ic_history
import io.github.sanketdebnath.engawa.ui.resources.ic_incognito
import io.github.sanketdebnath.engawa.ui.resources.ic_language
import io.github.sanketdebnath.engawa.ui.resources.ic_replace
import io.github.sanketdebnath.engawa.ui.resources.ic_suggestion
import io.github.sanketdebnath.engawa.ui.resources.ic_timelapse
import io.github.sanketdebnath.engawa.ui.resources.online_variant
import io.github.sanketdebnath.engawa.ui.resources.share
import io.github.sanketdebnath.engawa.ui.resources.statistics
import io.github.sanketdebnath.engawa.ui.resources.text_delete_local_manga
import io.github.sanketdebnath.engawa.ui.resources.text_file_sizes
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Everything that can be done with the open manga and has no button of its own. */
@Composable
fun detailsEntries(
	details: DetailsState,
	model: DetailsViewModel,
	state: WindowState,
	onDelete: () -> Unit,
): List<MenuEntry> {
	val remote by model.remoteManga.collectAsState()
	val hasStats by model.isStatsAvailable.collectAsState()
	val manga = details.details.toManga()
	val local = details.details.local
	val website = webAddress(manga.publicUrl)
	return listOfNotNull(
		MenuEntry(stringResource(Res.string.details_read_incognito), vectorResource(Res.drawable.ic_incognito)) {
			details.readerAt(isIncognito = true)?.let(state::read)
		}.takeIf { details.isReadEnabled && !details.history.isIncognitoMode },
		MenuEntry(stringResource(Res.string.categories), Icons.Categories) {
			state.panel = Panel.KeepIn(listOf(manga))
		},
		MenuEntry(stringResource(Res.string.details_more_like_this), vectorResource(Res.drawable.ic_suggestion)) {
			state.openPage(Page.Related(manga))
		},
		MenuEntry(stringResource(Res.string.details_same_title), Icons.Search) {
			state.openPage(Page.Search(manga.title, SearchKind.TITLE))
		},
		MenuEntry(stringResource(Res.string.details_move_source), vectorResource(Res.drawable.ic_replace)) {
			state.openPage(Page.Move(manga))
		}.takeUnless { manga.isLocal },
		MenuEntry(stringResource(Res.string.statistics), vectorResource(Res.drawable.ic_timelapse)) {
			state.panel = Panel.MangaStats(manga)
		}.takeIf { hasStats },
		MenuEntry(stringResource(Res.string.edit), vectorResource(Res.drawable.ic_edit)) {
			state.openPage(Page.Edit(model, details.details.withoutOverride()))
		},
		remote?.let {
			MenuEntry(stringResource(Res.string.online_variant), vectorResource(Res.drawable.ic_language)) {
				state.openPage(Page.Details(it))
			}
		},
		website?.let {
			MenuEntry(stringResource(Res.string.details_website), Icons.OpenExternal, startsGroup = true) { openWebsite(it) }
		},
		MenuEntry(stringResource(Res.string.share), Icons.Share) { state.panel = Panel.Share(manga) },
		local?.let {
			MenuEntry(stringResource(Res.string.details_files), vectorResource(Res.drawable.ic_folder_file)) {
				openFolder(it.file)
			}
		},
		MenuEntry(
			stringResource(Res.string.details_forget),
			vectorResource(Res.drawable.ic_history),
			startsGroup = true,
			onClick = model::removeFromHistory,
		).takeIf { details.history.history != null },
		local?.let {
			MenuEntry(stringResource(Res.string.details_delete_files), Icons.Delete, onClick = onDelete)
		},
	)
}

@Composable
fun DeleteFilesDialog(details: DetailsState, onDismiss: () -> Unit, onConfirm: () -> Unit) {
	CloseOnEscape(onDismiss)
	val size = fileSizeText(details.localSize, stringResource(Res.string.text_file_sizes))
	EngawaDialog(
		title = stringResource(Res.string.text_delete_local_manga, details.details.toManga().title),
		onDismiss = onDismiss,
		buttons = {
			DialogButton(cancelText(), onDismiss)
			DialogButton(stringResource(Res.string.details_delete_files), onConfirm, isPrimary = true)
		},
	) {
		val text = if (details.details.isLocal) Res.string.delete_frees_forever else Res.string.delete_frees_chapters
		Text(stringResource(text, size), style = MaterialTheme.typography.bodyLarge)
	}
}
