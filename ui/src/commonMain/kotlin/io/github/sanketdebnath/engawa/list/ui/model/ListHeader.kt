package io.github.sanketdebnath.engawa.list.ui.model

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.model.DateTimeAgo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaChapter

/** A title inside a list. The texts of a language are only known where it is drawn. */
@ConsistentCopyVisibility
data class ListHeader private constructor(private val content: Any) : ListModel {

	constructor(text: String) : this(content = text)

	constructor(text: StringResource) : this(content = text)

	constructor(chapter: MangaChapter) : this(content = chapter)

	constructor(date: DateTimeAgo) : this(content = date)

	@Composable
	fun text(): String = when (content) {
		is String -> content
		is StringResource -> stringResource(content)
		is DateTimeAgo -> content.text()
		is MangaChapter -> content.displayTitle()
		else -> error("$content is no title")
	}
}
