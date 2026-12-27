package io.github.sanketdebnath.engawa.list.domain

import io.github.sanketdebnath.engawa.core.model.distinctByTitle
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.core.ui.model.MangaOverride
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaDetailedListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaGridModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import io.github.sanketdebnath.engawa.tracker.domain.TrackingRepository
import io.github.sanketdebnath.engawa.tracker.domain.model.TrackingLogItem
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.util.suspendlazy.suspendLazy

/** The `flags` name the badges to leave out. */
class MangaListMapper(
	private val settings: AppSettings,
	private val trackingRepository: TrackingRepository,
	private val historyRepository: HistoryRepository,
	private val favouritesRepository: FavouritesRepository,
	private val localMangaIndex: LocalMangaIndex,
	private val dataRepository: MangaDataRepository,
) {

	private val warningTags = suspendLazy {
		Res.readBytes("files/tags_warnlist").decodeToString()
			.lineSequence()
			.map { it.trim() }
			.filterTo(HashSet()) { it.isNotEmpty() }
	}

	suspend fun toListModelList(
		manga: Collection<Manga>,
		mode: ListMode,
		flags: Int = DEFAULTS,
	): List<MangaListModel> = ArrayList<MangaListModel>(manga.size).apply {
		toListModelList(
			destination = this,
			manga = manga,
			mode = mode,
			flags = flags,
		)
	}

	suspend fun toListModelList(
		destination: MutableCollection<in MangaListModel>,
		manga: Collection<Manga>,
		mode: ListMode,
		flags: Int = DEFAULTS,
	) {
		val options = getOptions(flags)
		val overrides = dataRepository.getOverrides()
		manga.mapTo(destination) {
			toListModelImpl(it, mode, options, overrides[it.id])
		}
	}

	suspend fun toListModel(
		manga: Manga,
		mode: ListMode,
		flags: Int = DEFAULTS,
	): MangaListModel = toListModelImpl(
		manga = manga,
		mode = mode,
		options = getOptions(flags),
		override = dataRepository.getOverride(manga.id),
	)

	suspend fun toFeedItem(logItem: TrackingLogItem) = FeedItem(
		id = logItem.id,
		override = dataRepository.getOverride(logItem.manga.id),
		count = logItem.chapters.size,
		manga = logItem.manga,
		isNew = logItem.isNew,
	)

	suspend fun mapTags(tags: Collection<MangaTag>): List<ChipsView.ChipModel> {
		val warnings = if (settings.isTagsWarningsEnabled) warningTags.get() else emptySet()
		return tags.distinctByTitle().map {
			ChipsView.ChipModel(
				isWarning = it.title.lowercase() in warnings,
				title = it.title,
				data = it,
			)
		}
	}

	private suspend fun toCompactListModel(
		manga: Manga,
		override: MangaOverride?,
	) = MangaCompactListModel(
		manga = manga,
		override = override,
		subtitle = manga.genreNames.joinToString(),
		counter = getCounter(manga.id),
	)

	private suspend fun toDetailedListModel(
		manga: Manga,
		options: Int,
		override: MangaOverride?,
	) = MangaDetailedListModel(
		subtitle = manga.altTitles.firstOrNull(),
		manga = manga,
		override = override,
		counter = getCounter(manga.id),
		progress = getProgress(manga.id, options),
		isFavorite = isFavorite(manga.id, options),
		isSaved = isSaved(manga.id, options),
		tags = mapTags(manga.tags),
	)

	private suspend fun toGridModel(
		manga: Manga,
		options: Int,
		override: MangaOverride?
	) = MangaGridModel(
		manga = manga,
		override = override,
		counter = getCounter(manga.id),
		progress = getProgress(manga.id, options),
		isFavorite = isFavorite(manga.id, options),
		isSaved = isSaved(manga.id, options),
	)

	private suspend fun toListModelImpl(
		manga: Manga,
		mode: ListMode,
		options: Int,
		override: MangaOverride?,
	): MangaListModel = when (mode) {
		ListMode.LIST -> toCompactListModel(manga, override)
		ListMode.DETAILED_LIST -> toDetailedListModel(manga, options, override)
		ListMode.GRID -> toGridModel(manga, options, override)
	}

	private suspend fun getCounter(mangaId: Long): Int {
		return if (settings.isTrackerEnabled) {
			trackingRepository.getNewChaptersCount(mangaId)
		} else {
			0
		}
	}

	private suspend fun getProgress(mangaId: Long, options: Int): ReadingProgress? {
		return if (options.isBadgeEnabled(PROGRESS)) {
			historyRepository.getProgress(mangaId, settings.progressIndicatorMode)
		} else {
			null
		}
	}

	private suspend fun isFavorite(mangaId: Long, options: Int): Boolean {
		return options.isBadgeEnabled(FAVORITE) && favouritesRepository.isFavorite(mangaId)
	}

	private suspend fun isSaved(mangaId: Long, options: Int): Boolean {
		return options.isBadgeEnabled(SAVED) && mangaId in localMangaIndex
	}

	private fun Int.isBadgeEnabled(badge: Int) = this and badge == badge

	private fun getOptions(flags: Int): Int = (settings.getMangaListBadges() or PROGRESS) and flags.inv()

	companion object {

		private const val NONE = 0
		private const val SAVED = 1
		private const val PROGRESS = 2
		private const val FAVORITE = 4

		const val DEFAULTS = NONE
		const val NO_SAVED = SAVED
		const val NO_PROGRESS = PROGRESS
		const val NO_FAVORITE = FAVORITE
	}
}
