package io.github.sanketdebnath.engawa.download.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.DownloadFormat
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.settings.storage.DirectoryModel

private const val MAX_BARS = 72

private val segments = listOf(DownloadChoice.NEXT, DownloadChoice.UNREAD, DownloadChoice.WHOLE)

/** The default folder of the system has no path of its own. */
val DirectoryModel.pathKey: String
	get() = file?.path.orEmpty()

class DownloadOptionActions(
	val onChoose: (DownloadChoice) -> Unit,
	val onNextCount: (Int) -> Unit,
	val onFirstCount: (Int) -> Unit,
	val onBranch: (String?) -> Unit,
	val onDestination: (DirectoryModel) -> Unit,
	val onFormat: (DownloadFormat) -> Unit,
	val onStartingNow: (Boolean) -> Unit,
)

/** @param titles null for one manga, which the screen behind the sheet already names */
@Composable
fun DownloadSummary(
	titles: String?,
	count: Int,
	chosen: ChosenChapters?,
	size: String?,
	isLoading: Boolean,
) {
	Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
		if (count > 0) {
			Text(
				text = pluralStringResource(R.plurals.chapters, count, count),
				style = MaterialTheme.typography.displaySmall.copy(
					fontSize = 52.sp,
					lineHeight = 56.sp,
					letterSpacing = (-0.03).em,
				),
			)
		} else if (isLoading) {
			LoadingMark()
		}
		val range = chosen?.range?.let { (first, last) ->
			if (first == last) {
				stringResource(R.string.chapter_number, first)
			} else {
				stringResource(R.string.sheet_download_range, first, last)
			}
		}
		val detail = when {
			size == null -> range
			range == null -> stringResource(R.string.download_about_size, size)
			else -> stringResource(R.string.download_range_about_size, range, size)
		}
		for (line in listOfNotNull(detail, titles)) {
			Text(
				text = line,
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
	if (chosen != null) {
		ChapterBars(chosen)
	} else if (titles == null && !isLoading && count == 0) {
		Text(stringResource(R.string.deck_no_chapters), style = MaterialTheme.typography.bodyLarge)
	}
}

/** Decorative, because the chosen range is also written above it. */
@Composable
private fun ChapterBars(chosen: ChosenChapters) {
	val colors = MaterialTheme.colorScheme
	val bars = remember(chosen) { chosen.toBars(MAX_BARS) }
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.height(40.dp),
		horizontalArrangement = Arrangement.spacedBy(1.5.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		for (bar in bars) {
			Box(
				Modifier
					.weight(1f)
					.height(if (bar == ChapterBar.CHOSEN) 40.dp else 18.dp)
					.background(
						color = when (bar) {
							ChapterBar.BEFORE -> colors.onSurfaceVariant
							ChapterBar.CHOSEN -> colors.onSurface
							ChapterBar.AFTER -> colors.secondaryContainer
						},
						shape = RoundedCornerShape(2.dp),
					),
			)
		}
	}
}

/** @param isCounted false for several manga, where one number would read as the count of each */
@Composable
fun DownloadChoices(
	counts: Map<DownloadChoice, Int>,
	choice: DownloadChoice,
	isCounted: Boolean,
	onChoose: (DownloadChoice) -> Unit,
) {
	val items = segments.filter {
		val count = counts[it] ?: 0
		// Near the end of a manga, the next few chapters are all the unread ones
		val isRepeated = it == DownloadChoice.UNREAD && it != choice && count == counts[DownloadChoice.NEXT]
		count > 0 && !isRepeated
	}
	if (items.isNotEmpty()) {
		SegmentedRow(
			items = items,
			isSelected = { it == choice },
			nameOf = { segmentName(it, counts[it] ?: 0, isCounted) },
			onClick = onChoose,
		)
	}
}

@Composable
private fun segmentName(choice: DownloadChoice, count: Int, isCounted: Boolean): String = when (choice) {
	DownloadChoice.NEXT -> if (isCounted) {
		stringResource(R.string.download_next, count)
	} else {
		stringResource(R.string.download_next_chapters)
	}

	DownloadChoice.UNREAD -> if (isCounted) {
		stringResource(R.string.download_unread, count)
	} else {
		stringResource(R.string.download_unread_chapters)
	}

	DownloadChoice.WHOLE -> if (isCounted) {
		stringResource(R.string.download_all, count)
	} else {
		stringResource(R.string.chapters_all)
	}

	DownloadChoice.FIRST,
	DownloadChoice.BRANCH -> error("Not a segment")
}

@Composable
fun DownloadOptions(
	options: ChapterSelectOptions,
	choice: DownloadChoice,
	destinations: List<DirectoryModel>,
	destination: DirectoryModel?,
	format: DownloadFormat?,
	isStartingNow: Boolean,
	actions: DownloadOptionActions,
) {
	val rowCount = 4
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		MenuRow(
			title = stringResource(R.string.sheet_download_save_in),
			support = destination?.label() ?: stringResource(R.string.system_default),
			corners = Corners.column(0, rowCount, 26.dp),
			items = destinations.map { item ->
				LibraryMenuItem(item.label(), isSelected = item == destination) { actions.onDestination(item) }
			},
		)
		MenuRow(
			title = stringResource(R.string.sheet_download_file_type),
			support = stringResource((format ?: DownloadFormat.AUTOMATIC).title),
			corners = Corners.column(1, rowCount, 26.dp),
			items = DownloadFormat.entries.map { item ->
				LibraryMenuItem(stringResource(item.title), isSelected = item == format) { actions.onFormat(item) }
			},
		)
		MenuRow(
			title = stringResource(R.string.download_which),
			support = whichSupport(options, choice),
			corners = Corners.column(2, rowCount, 26.dp),
			items = nextItems(options, choice, actions) +
				firstItems(options, choice, actions) +
				branchItems(options, choice, actions),
		)
		SwitchRow(
			title = stringResource(R.string.sheet_download_start_now),
			isChecked = isStartingNow,
			corners = Corners.column(3, rowCount, 26.dp),
			onChange = actions.onStartingNow,
			support = stringResource(R.string.sheet_download_start_later),
		)
	}
}

@Composable
private fun whichSupport(options: ChapterSelectOptions, choice: DownloadChoice): String = when (choice) {
	DownloadChoice.NEXT -> options.nextChapters?.let {
		stringResource(R.string.download_next_here, minOf(it.chaptersCount, it.maxAvailableCount))
	}

	DownloadChoice.FIRST -> options.firstChapters?.let {
		listOfNotNull(stringResource(R.string.download_first, it.chaptersCount), it.branch).joinToString()
	}

	DownloadChoice.BRANCH -> options.wholeBranch?.let { it.selectedBranch ?: stringResource(R.string.unknown) }

	DownloadChoice.UNREAD,
	DownloadChoice.WHOLE -> null
} ?: stringResource(R.string.download_which_hint)

/** The counts while this way of choosing is in use, and otherwise one entry that switches to it. */
@Composable
private fun nextItems(
	options: ChapterSelectOptions,
	choice: DownloadChoice,
	actions: DownloadOptionActions,
): List<LibraryMenuItem> {
	val macro = options.nextChapters ?: return emptyList()
	if (choice != DownloadChoice.NEXT) {
		return listOf(
			LibraryMenuItem(stringResource(R.string.download_from_here)) { actions.onChoose(DownloadChoice.NEXT) },
		)
	}
	return chapterCounts(macro.maxAvailableCount).map { count ->
		LibraryMenuItem(
			title = stringResource(R.string.download_next, count),
			isSelected = count == macro.chaptersCount,
		) { actions.onNextCount(count) }
	}
}

@Composable
private fun firstItems(
	options: ChapterSelectOptions,
	choice: DownloadChoice,
	actions: DownloadOptionActions,
): List<LibraryMenuItem> {
	val macro = options.firstChapters ?: return emptyList()
	if (choice != DownloadChoice.FIRST) {
		return listOf(
			LibraryMenuItem(stringResource(R.string.download_from_start)) { actions.onChoose(DownloadChoice.FIRST) },
		)
	}
	return chapterCounts(macro.maxAvailableCount).map { count ->
		LibraryMenuItem(
			title = stringResource(R.string.download_first, count),
			isSelected = count == macro.chaptersCount,
		) { actions.onFirstCount(count) }
	}
}

@Composable
private fun branchItems(
	options: ChapterSelectOptions,
	choice: DownloadChoice,
	actions: DownloadOptionActions,
): List<LibraryMenuItem> {
	val macro = options.wholeBranch ?: return emptyList()
	if (choice != DownloadChoice.BRANCH) {
		return listOf(
			LibraryMenuItem(stringResource(R.string.download_one_translation)) {
				actions.onChoose(DownloadChoice.BRANCH)
			},
		)
	}
	val unknown = stringResource(R.string.unknown)
	return macro.branches.map { (branch, count) ->
		LibraryMenuItem(
			title = stringResource(R.string.details_translation_count, branch ?: unknown, count),
			isSelected = branch == macro.selectedBranch,
		) { actions.onBranch(branch) }
	}
}

/** A row that opens its choices in a menu. */
@Composable
private fun MenuRow(title: String, support: String, corners: Corners, items: List<LibraryMenuItem>) {
	var isOpen by remember { mutableStateOf(false) }
	Box {
		ActionRow(
			title = title,
			corners = corners,
			onClick = { isOpen = true },
			support = support,
			trailing = { Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null) },
		)
		LibraryMenu(items, isOpen) { isOpen = false }
	}
}

/** The name of the folder, never its path. */
@Composable
private fun DirectoryModel.label(): String {
	val name = title ?: stringResource(titleRes)
	if (available <= 0L) {
		return name
	}
	val free = stringResource(R.string.size_free, FileSize.BYTES.format(LocalContext.current, available))
	return stringResource(R.string.download_folder_free, name, free)
}

private val DownloadFormat.title: Int
	get() = when (this) {
		DownloadFormat.AUTOMATIC -> R.string.download_format_auto
		DownloadFormat.SINGLE_CBZ -> R.string.single_cbz_file
		DownloadFormat.MULTIPLE_CBZ -> R.string.multiple_cbz_files
	}
