package io.github.sanketdebnath.engawa.core.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.parser.favicon.faviconUri
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

fun ListFilterOption.toChipModel(isChecked: Boolean) = ChipsView.ChipModel(
	title = titleText,
	titleResId = titleResId,
	icon = iconResId,
	iconData = (this as? ListFilterOption.Source)?.mangaSource?.faviconUri(),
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

/** Zero when the option is named by its [titleText]. */
@get:StringRes
private val ListFilterOption.titleResId: Int
	get() = when (this) {
		ListFilterOption.Downloaded -> R.string.on_device
		ListFilterOption.Macro.COMPLETED -> R.string.status_completed
		ListFilterOption.Macro.NEW_CHAPTERS -> R.string.new_chapters
		ListFilterOption.Macro.FAVORITE -> R.string.favourites
		ListFilterOption.Macro.NSFW -> R.string.nsfw
		ListFilterOption.SFW -> R.string.sfw
		ListFilterOption.NOT_FAVORITE -> R.string.not_in_favorites
		is ListFilterOption.Branch -> if (name == null) R.string.system_default else 0
		is ListFilterOption.Source -> when (mangaSource.unwrap()) {
			is ExternalMangaSource -> R.string.external_source
			LocalMangaSource -> R.string.local_storage
			else -> 0
		}

		is ListFilterOption.Inverted -> error("$this has no title")
		is ListFilterOption.Tag,
		is ListFilterOption.Favorite -> 0
	}

@get:DrawableRes
private val ListFilterOption.iconResId: Int
	get() = when (this) {
		ListFilterOption.Downloaded -> R.drawable.ic_storage
		ListFilterOption.Macro.COMPLETED -> R.drawable.ic_state_finished
		ListFilterOption.Macro.NEW_CHAPTERS -> R.drawable.ic_updated
		ListFilterOption.Macro.FAVORITE,
		is ListFilterOption.Favorite -> R.drawable.ic_heart_outline

		ListFilterOption.Macro.NSFW -> R.drawable.ic_nsfw
		ListFilterOption.SFW -> R.drawable.ic_sfw
		ListFilterOption.NOT_FAVORITE -> R.drawable.ic_heart_off
		is ListFilterOption.Branch -> R.drawable.ic_language
		is ListFilterOption.Tag -> R.drawable.ic_tag
		is ListFilterOption.Source -> R.drawable.ic_web
		is ListFilterOption.Inverted -> error("$this has no icon")
	}
