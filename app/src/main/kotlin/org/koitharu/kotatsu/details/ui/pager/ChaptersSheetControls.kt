package org.koitharu.kotatsu.details.ui.pager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.details.ui.pager.pages.ThumbRow
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.reader.ui.pager.ReaderPage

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
		LibraryMenuItem(stringResource(R.string.details_newest_first), R.drawable.ic_sort_desc, isReversed) {
			viewModel.setChaptersReversed(!isReversed)
		},
		LibraryMenuItem(stringResource(R.string.chapters_grid_view), R.drawable.ic_grid, isGrid) {
			viewModel.setChaptersInGridView(!isGrid)
		},
		LibraryMenuItem(stringResource(R.string.details_on_device_only), R.drawable.ic_storage, isDownloadedOnly) {
			viewModel.isDownloadedOnly.value = !isDownloadedOnly
		}.takeIf { details?.local != null },
		LibraryMenuItem(stringResource(R.string.details_select_chapters), R.drawable.ic_select_group) {
			controls.start()
		},
	)
}
