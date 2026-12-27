package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.desktop.LibraryManga
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.chapters_total
import io.github.sanketdebnath.engawa.desktop.resources.continue_reading
import io.github.sanketdebnath.engawa.desktop.resources.loading_chapters
import io.github.sanketdebnath.engawa.desktop.resources.new_chapters
import io.github.sanketdebnath.engawa.desktop.resources.no_chapters
import io.github.sanketdebnath.engawa.desktop.resources.position
import io.github.sanketdebnath.engawa.desktop.resources.position_new
import io.github.sanketdebnath.engawa.desktop.resources.position_page
import io.github.sanketdebnath.engawa.desktop.resources.read_again
import io.github.sanketdebnath.engawa.desktop.resources.read_all
import io.github.sanketdebnath.engawa.desktop.resources.start_reading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun positionText(item: LibraryManga, details: MangaDetails): String {
	val chapters = (details as? MangaDetails.Ready)?.chapters
	val number = item.history?.let { history -> chapters?.find { it.id == history.chapterId }?.numberString() }
	return when {
		item.isFinished -> stringResource(Res.string.read_all)
		number != null && item.newChapters > 0 -> stringResource(Res.string.position_new, number, item.newChapters)
		number != null -> stringResource(Res.string.position, number, item.history.page + 1)
		item.newChapters > 0 -> stringResource(Res.string.new_chapters, item.newChapters)
		item.history != null -> stringResource(Res.string.position_page, item.history.page + 1)
		chapters == null -> stringResource(Res.string.loading_chapters)
		chapters.isEmpty() -> stringResource(Res.string.no_chapters)
		else -> stringResource(Res.string.chapters_total, chapters.size)
	}
}

fun readLabel(item: LibraryManga): StringResource = when {
	item.history == null -> Res.string.start_reading
	item.isFinished -> Res.string.read_again
	else -> Res.string.continue_reading
}
