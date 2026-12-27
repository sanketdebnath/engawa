package io.github.sanketdebnath.engawa.details.ui.pager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.chapters_grid_view
import io.github.sanketdebnath.engawa.ui.resources.details_newest_first
import io.github.sanketdebnath.engawa.ui.resources.details_on_device_only
import io.github.sanketdebnath.engawa.ui.resources.details_select_chapters
import io.github.sanketdebnath.engawa.ui.resources.ic_grid
import io.github.sanketdebnath.engawa.ui.resources.ic_select_group
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_desc
import io.github.sanketdebnath.engawa.ui.resources.ic_storage
import org.jetbrains.compose.resources.stringResource

/** The selection of the open tab of the chapters sheet. */
internal class SelectionControls(
	val isSelecting: Boolean,
	val ids: Set<Long>,
	val set: (Set<Long>) -> Unit,
	val start: () -> Unit,
	val toggle: (Long) -> Unit,
	val stop: () -> Unit,
) {

	/** A tap selects while selecting, and opens otherwise. */
	fun toggleOr(id: Long, open: () -> Unit) = if (isSelecting) toggle(id) else open()
}

internal fun List<ThumbRow>.selectedPages(ids: Set<Long>): Set<ReaderPage> = mapNotNullTo(LinkedHashSet()) { row ->
	(row as? ThumbRow.Page)?.thumbnail?.page?.takeIf { it.id in ids }
}

@Composable
internal fun chapterMenu(viewModel: ChaptersPagesViewModel, controls: SelectionControls): List<LibraryMenuItem> {
	val isReversed by viewModel.isChaptersReversed.collectAsStateWithLifecycle()
	val isGrid by viewModel.isChaptersInGridView.collectAsStateWithLifecycle()
	val isDownloadedOnly by viewModel.isDownloadedOnly.collectAsStateWithLifecycle()
	val details by viewModel.mangaDetails.collectAsStateWithLifecycle()
	return listOfNotNull(
		LibraryMenuItem(stringResource(Res.string.details_newest_first), Res.drawable.ic_sort_desc, isReversed) {
			viewModel.setChaptersReversed(!isReversed)
		},
		LibraryMenuItem(stringResource(Res.string.chapters_grid_view), Res.drawable.ic_grid, isGrid) {
			viewModel.setChaptersInGridView(!isGrid)
		},
		LibraryMenuItem(stringResource(Res.string.details_on_device_only), Res.drawable.ic_storage, isDownloadedOnly) {
			viewModel.isDownloadedOnly.value = !isDownloadedOnly
		}.takeIf { details?.local != null },
		LibraryMenuItem(stringResource(Res.string.details_select_chapters), Res.drawable.ic_select_group) {
			controls.start()
		},
	)
}
