package io.github.sanketdebnath.engawa.core.model

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.core.ui.compose.pluginName
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Demographic
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaState
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

val MangaState.titleRes: StringResource
	get() = when (this) {
		MangaState.ONGOING -> Res.string.state_ongoing
		MangaState.FINISHED -> Res.string.state_finished
		MangaState.ABANDONED -> Res.string.state_abandoned
		MangaState.PAUSED -> Res.string.state_paused
		MangaState.UPCOMING -> Res.string.state_upcoming
		MangaState.RESTRICTED -> Res.string.unavailable
	}

val ContentRating.titleRes: StringResource
	get() = when (this) {
		ContentRating.SAFE -> Res.string.rating_safe
		ContentRating.SUGGESTIVE -> Res.string.rating_suggestive
		ContentRating.ADULT -> Res.string.rating_adult
	}

val Demographic.titleRes: StringResource
	get() = when (this) {
		Demographic.SHOUNEN -> Res.string.demographic_shounen
		Demographic.SHOUJO -> Res.string.demographic_shoujo
		Demographic.SEINEN -> Res.string.demographic_seinen
		Demographic.JOSEI -> Res.string.demographic_josei
		Demographic.KODOMO -> Res.string.demographic_kodomo
		Demographic.NONE -> Res.string.none
	}

val ContentType.titleRes: StringResource
	get() = when (this) {
		ContentType.MANGA -> Res.string.content_type_manga
		ContentType.HENTAI -> Res.string.content_type_hentai
		ContentType.COMICS -> Res.string.content_type_comics
		ContentType.OTHER -> Res.string.content_type_other
		ContentType.MANHWA -> Res.string.content_type_manhwa
		ContentType.MANHUA -> Res.string.content_type_manhua
		ContentType.NOVEL,
		ContentType.BOOK -> Res.string.content_type_novel
		ContentType.ONE_SHOT -> Res.string.content_type_one_shot
		ContentType.DOUJINSHI -> Res.string.content_type_doujinshi
		ContentType.IMAGE_SET -> Res.string.content_type_image_set
		ContentType.ARTIST_CG -> Res.string.content_type_artist_cg
		ContentType.GAME_CG -> Res.string.content_type_game_cg
	}

val ListSortOrder.titleRes: StringResource
	get() = when (this) {
		ListSortOrder.NEWEST -> Res.string.order_added
		ListSortOrder.OLDEST -> Res.string.order_oldest
		ListSortOrder.PROGRESS -> Res.string.progress
		ListSortOrder.UNREAD -> Res.string.unread
		ListSortOrder.ALPHABETIC -> Res.string.by_name
		ListSortOrder.ALPHABETIC_REVERSE -> Res.string.by_name_reverse
		ListSortOrder.RATING -> Res.string.by_rating
		ListSortOrder.RELEVANCE -> Res.string.by_relevance
		ListSortOrder.NEW_CHAPTERS -> Res.string.new_chapters
		ListSortOrder.LAST_READ -> Res.string.last_read
		ListSortOrder.LONG_AGO_READ -> Res.string.long_ago_read
		ListSortOrder.UPDATED -> Res.string.updated
	}

val SourcesSortOrder.titleRes: StringResource
	get() = when (this) {
		SourcesSortOrder.ALPHABETIC -> Res.string.by_name
		SourcesSortOrder.POPULARITY -> Res.string.popular
		SourcesSortOrder.MANUAL -> Res.string.manual
		SourcesSortOrder.LAST_USED -> Res.string.last_used
	}

@Composable
fun MangaSource.displayTitle(): String = when (val source = unwrap()) {
	is ParserMangaSource -> source.title
	LocalMangaSource -> stringResource(Res.string.local_storage)
	TestMangaSource -> stringResource(Res.string.test_parser)
	is ExternalMangaSource -> pluginName(source)
	else -> stringResource(Res.string.unknown)
}

/** What kind of source it is and in which language. */
@Composable
fun MangaSource.summary(): String? = when (val source = unwrap()) {
	is ParserMangaSource -> stringResource(
		Res.string.source_summary_pattern,
		stringResource(source.contentType.titleRes),
		source.locale.toLocale().languageName(),
	)

	is ExternalMangaSource -> stringResource(Res.string.external_source)
	else -> null
}

/** @param index tells chapters without a title and a number apart */
@Composable
fun MangaChapter.displayTitle(index: Int = -1): String {
	title?.takeIf { it.isNotBlank() }?.let { return it }
	val number = numberString()
	if (number == null) {
		val unnamed = stringResource(Res.string.unnamed_chapter)
		return if (index > 0) stringResource(Res.string.chapters_time_pattern, unnamed, index.toString()) else unnamed
	}
	val volume = volumeString() ?: return stringResource(Res.string.chapter_number, number)
	return stringResource(Res.string.chapter_volume_number, volume, number)
}
