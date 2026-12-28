package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelStore
import org.koitharu.kotatsu.parsers.model.Manga

enum class DetailsTab {
	CHAPTERS, PAGES, BOOKMARKS, RELATED
}

/** What lies over the open section until the reader goes back. The section is still there then. */
sealed class Page {

	/** Kept while the reader is open or another page lies over this one. */
	val models = ViewModelStore()

	class Statistics : Page()

	/** Everything about one manga. */
	class Details(val manga: Manga) : Page() {

		var tab by mutableStateOf(DetailsTab.CHAPTERS)
		var isReadShown by mutableStateOf(false)

		/** What is searched among the chapters. Null while the search box is closed. */
		var chapterQuery by mutableStateOf<String?>(null)
	}

	/** Manga like [manga], from the same source. */
	class Related(val manga: Manga) : Page() {

		var chosen by mutableStateOf<Long?>(null)
	}
}
