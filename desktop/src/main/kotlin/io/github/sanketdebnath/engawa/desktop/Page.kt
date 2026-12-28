package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelStore
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.settings.sources.catalog.CatalogSite
import io.github.sanketdebnath.engawa.settings.sources.catalog.CatalogSource
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcePreview
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcesCatalogViewModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

enum class DetailsTab {
	CHAPTERS, PAGES, BOOKMARKS, RELATED
}

/** What lies over the open section until the reader goes back. The section is still there then. */
sealed class Page {

	/** Kept while the reader is open or another page lies over this one. */
	val models = ViewModelStore()

	/** What the search box holds. */
	var query by mutableStateOf("")

	/** Whether it shows manga as a Deck or a grid. */
	open val isList = false

	class Statistics : Page()

	/**
	 * What one source offers.
	 *
	 * @param filter what is looked for at first, such as a genre
	 */
	class Source(val source: MangaSource, val filter: MangaListFilter = MangaListFilter.EMPTY) : Page() {

		override val isList = true
		var chosen by mutableStateOf<Long?>(null)

		init {
			query = filter.query.orEmpty()
		}
	}

	/** Looks in the library and, once the reader asks for it, in every source. */
	class Search(query: String = "", kind: SearchKind = SearchKind.SIMPLE) : Page() {

		private var asked by mutableStateOf(query to kind)

		/** What the results are for. Null while the reader is still typing. */
		val question: Pair<String, SearchKind>?
			get() = asked.takeIf { (text) -> text.isNotBlank() && text == this.query }
		override val isList: Boolean
			get() = question != null
		var isDeck by mutableStateOf(false)
		var chosen by mutableStateOf<Long?>(null)

		init {
			this.query = query
		}

		fun ask(text: String, kind: SearchKind) {
			query = text
			asked = text to kind
			chosen = null
		}
	}

	/** Every genre of a source, to choose from for its [filter]. */
	class Genres(val filter: FilterCoordinator) : Page()

	/** The sources that can be added. */
	class Catalogue : Page()

	/** What [site] shows before it is added. The [catalogue] knows what is added by now. */
	class LookInside(
		val catalogue: SourcesCatalogViewModel,
		val site: CatalogSite,
		version: CatalogSource,
	) : Page() {

		var source by mutableStateOf(version.source)

		/** What the versions looked at so far have answered. */
		val previews = mutableStateMapOf<ParserMangaSource, SourcePreview>()
	}

	/** The order of the added sources. */
	class Arrange : Page()

	/** Everything about one manga. */
	class Details(val manga: Manga) : Page() {

		var tab by mutableStateOf(DetailsTab.CHAPTERS)
		var isReadShown by mutableStateOf(false)

		/** What is searched among the chapters. Null while the search box is closed. */
		var chapterQuery by mutableStateOf<String?>(null)
	}

	/** Manga like [manga], from the same source. */
	class Related(val manga: Manga) : Page() {

		override val isList = true
		var chosen by mutableStateOf<Long?>(null)
	}

	/** The other sources that have [manga], to go on reading it there. */
	class Move(val manga: Manga) : Page()

	/** The categories of the favourites, to change them. */
	class Categories : Page()

	/** What the reader changes about the manga of [details]. */
	class Edit(val details: DetailsViewModel, val manga: Manga) : Page() {

		/** Null until the reader types. An empty name stands for the original one. */
		var name by mutableStateOf<String?>(null)
	}

	/** @param onPick gets the address of the chosen page */
	class PickPage(val details: DetailsViewModel, val onPick: (String) -> Unit) : Page()

	/** The cover at [url] in the whole window. */
	class Cover(val manga: Manga, val url: String) : Page()
}

/** What slides in at the right and dims the rest until it is closed. */
sealed interface Panel {

	/** The categories that [manga] are in. */
	data class KeepIn(val manga: List<Manga>) : Panel

	/**
	 * @param id null for a new category
	 * @param from comes back when this one closes
	 */
	data class Category(val id: Long?, val from: Panel? = null) : Panel

	data class Share(val manga: Manga) : Panel

	/** Brings in files and folders of the reader. */
	data object Import : Panel

	/** More manga by [name]. */
	data class Author(val name: String, val source: MangaSource) : Panel

	/** More manga with [tag]. */
	data class Genre(val tag: MangaTag) : Panel

	/** How much of [manga] was read, and when. */
	data class MangaStats(val manga: Manga) : Panel

	/** What a source or the files on this computer are narrowed down to. */
	data class Filter(val filter: FilterCoordinator) : Panel

	/** The language and the kinds that the catalogue shows. */
	data class CatalogueFilter(val catalogue: SourcesCatalogViewModel) : Panel
}
