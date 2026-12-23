package org.koitharu.kotatsu.download.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.DownloadFormat
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.library.ui.LibraryMenu
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.settings.storage.DirectoryModel

private const val MAX_BARS = 72

/** The default folder of the system has no path of its own. */
val DirectoryModel.pathKey: String
	get() = file?.path.orEmpty()

class DownloadOptionActions(
	val onFirstCount: (Int) -> Unit,
	val onUnreadCount: (Int) -> Unit,
	val onBranch: (String?) -> Unit,
	val onDestination: (DirectoryModel) -> Unit,
	val onFormat: (DownloadFormat) -> Unit,
	val onStartingNow: (Boolean) -> Unit,
)

@Composable
fun DownloadSummary(
	titles: String,
	mangaCount: Int,
	count: Int,
	chosen: ChosenChapters?,
	isLoading: Boolean,
) {
	Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
		if (count > 0) {
			Text(
				text = pluralStringResource(R.plurals.chapters, count, count),
				style = MaterialTheme.typography.headlineSmall.copy(fontSize = 44.sp, lineHeight = 48.sp),
			)
		} else if (isLoading) {
			LoadingMark()
		}
		val range = chosen?.range
		if (range != null) {
			Text(
				text = if (range.first == range.second) {
					stringResource(R.string.chapter_number, range.first)
				} else {
					stringResource(R.string.sheet_download_range, range.first, range.second)
				},
				style = MaterialTheme.typography.bodyLarge,
			)
		}
		Text(
			text = titles,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
	if (chosen != null) {
		ChapterBars(chosen)
	} else if (mangaCount == 1 && !isLoading && count == 0) {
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

@Composable
fun DownloadChoices(
	options: ChapterSelectOptions,
	choice: DownloadChoice,
	onChoose: (DownloadChoice) -> Unit,
) {
	FlowRow(
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		for (item in DownloadChoice.entries) {
			if (options.macroOf(item) != null) {
				ChoiceChip(stringResource(item.title), isSelected = item == choice, onClick = { onChoose(item) })
			}
		}
	}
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
	val hasDetail = choice != DownloadChoice.WHOLE && options.macroOf(choice) != null
	val rowCount = if (hasDetail) 4 else 3
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		if (hasDetail) {
			ChoiceDetail(options, choice, Corners.column(0, rowCount, 26.dp), actions)
		}
		MenuRow(
			title = stringResource(R.string.sheet_download_save_in),
			support = destination?.label() ?: stringResource(R.string.system_default),
			corners = Corners.column(rowCount - 3, rowCount, 26.dp),
			items = destinations.map { item ->
				LibraryMenuItem(item.label(), isSelected = item == destination) { actions.onDestination(item) }
			},
		)
		MenuRow(
			title = stringResource(R.string.sheet_download_file_type),
			support = stringResource((format ?: DownloadFormat.AUTOMATIC).title),
			corners = Corners.column(rowCount - 2, rowCount, 26.dp),
			items = DownloadFormat.entries.map { item ->
				LibraryMenuItem(stringResource(item.title), isSelected = item == format) { actions.onFormat(item) }
			},
		)
		SwitchRow(
			title = stringResource(R.string.sheet_download_start_now),
			isChecked = isStartingNow,
			corners = Corners.column(rowCount - 1, rowCount, 26.dp),
			onChange = actions.onStartingNow,
			support = stringResource(R.string.sheet_download_start_later),
		)
	}
}

@Composable
private fun ChoiceDetail(
	options: ChapterSelectOptions,
	choice: DownloadChoice,
	corners: Corners,
	actions: DownloadOptionActions,
) {
	val howMany = stringResource(R.string.sheet_download_how_many)
	when (choice) {
		DownloadChoice.WHOLE -> Unit
		DownloadChoice.FIRST -> options.firstChapters?.let { macro ->
			MenuRow(
				title = howMany,
				support = listOfNotNull(macro.chaptersCount.toString(), macro.branch).joinToString(),
				corners = corners,
				items = chapterCounts(macro.maxAvailableCount).map { count ->
					LibraryMenuItem(count.toString(), isSelected = count == macro.chaptersCount) {
						actions.onFirstCount(count)
					}
				},
			)
		}

		DownloadChoice.UNREAD -> options.unreadChapters?.let { macro ->
			val all = stringResource(R.string.chapters_all)
			val isAll = macro.chaptersCount == Int.MAX_VALUE
			MenuRow(
				title = howMany,
				support = if (isAll) all else macro.chaptersCount.toString(),
				corners = corners,
				items = chapterCounts(macro.maxAvailableCount).map { count ->
					LibraryMenuItem(count.toString(), isSelected = count == macro.chaptersCount) {
						actions.onUnreadCount(count)
					}
				} + LibraryMenuItem(all, isSelected = isAll) { actions.onUnreadCount(Int.MAX_VALUE) },
			)
		}

		DownloadChoice.BRANCH -> options.wholeBranch?.let { macro ->
			val unknown = stringResource(R.string.unknown)
			MenuRow(
				title = stringResource(R.string.sheet_download_translation),
				support = macro.selectedBranch ?: unknown,
				corners = corners,
				items = macro.branches.map { (branch, count) ->
					LibraryMenuItem(
						title = stringResource(R.string.details_translation_count, branch ?: unknown, count),
						isSelected = branch == macro.selectedBranch,
					) { actions.onBranch(branch) }
				},
			)
		}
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

@Composable
private fun DirectoryModel.label(): String {
	val name = title ?: stringResource(titleRes)
	return file?.path?.let { "$name\n$it" } ?: name
}

private val DownloadFormat.title: Int
	get() = when (this) {
		DownloadFormat.AUTOMATIC -> R.string.automatic
		DownloadFormat.SINGLE_CBZ -> R.string.single_cbz_file
		DownloadFormat.MULTIPLE_CBZ -> R.string.multiple_cbz_files
	}
