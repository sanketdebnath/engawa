package io.github.sanketdebnath.engawa.core.model

import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.external_source
import io.github.sanketdebnath.engawa.ui.resources.favourites
import io.github.sanketdebnath.engawa.ui.resources.local_storage
import io.github.sanketdebnath.engawa.ui.resources.new_chapters
import io.github.sanketdebnath.engawa.ui.resources.not_in_favorites
import io.github.sanketdebnath.engawa.ui.resources.nsfw
import io.github.sanketdebnath.engawa.ui.resources.on_device
import io.github.sanketdebnath.engawa.ui.resources.sfw
import io.github.sanketdebnath.engawa.ui.resources.status_completed
import io.github.sanketdebnath.engawa.ui.resources.system_default
import org.jetbrains.compose.resources.StringResource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

fun ListFilterOption.toChipModel(isChecked: Boolean) = ChipsView.ChipModel(
	title = titleText,
	titleRes = titleRes,
	isChecked = isChecked,
	counter = if (this is ListFilterOption.Branch) chaptersCount else 0,
	data = this,
)

private val ListFilterOption.titleText: String?
	get() = when (this) {
		is ListFilterOption.Branch -> name
		is ListFilterOption.Tag -> tag.title
		is ListFilterOption.Favorite -> title
		is ListFilterOption.Source -> (mangaSource.unwrap() as? ParserMangaSource)?.title
		is ListFilterOption.Inverted,
		is ListFilterOption.Macro,
		ListFilterOption.Downloaded -> null
	}

/** Null when the option is named by its [titleText]. */
private val ListFilterOption.titleRes: StringResource?
	get() = when (this) {
		ListFilterOption.Downloaded -> Res.string.on_device
		ListFilterOption.Macro.COMPLETED -> Res.string.status_completed
		ListFilterOption.Macro.NEW_CHAPTERS -> Res.string.new_chapters
		ListFilterOption.Macro.FAVORITE -> Res.string.favourites
		ListFilterOption.Macro.NSFW -> Res.string.nsfw
		ListFilterOption.SFW -> Res.string.sfw
		ListFilterOption.NOT_FAVORITE -> Res.string.not_in_favorites
		is ListFilterOption.Branch -> if (name == null) Res.string.system_default else null
		is ListFilterOption.Source -> when (mangaSource.unwrap()) {
			is ExternalMangaSource -> Res.string.external_source
			LocalMangaSource -> Res.string.local_storage
			else -> null
		}

		is ListFilterOption.Inverted -> error("$this has no title")
		is ListFilterOption.Tag,
		is ListFilterOption.Favorite -> null
	}
