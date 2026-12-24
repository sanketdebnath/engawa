package org.koitharu.kotatsu.reader.ui

import android.net.Uri
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koitharu.kotatsu.core.model.LocalMangaSource
import org.koitharu.kotatsu.local.data.LocalStorageCache
import org.koitharu.kotatsu.local.data.PageCache
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.reader.domain.PageLoader
import javax.inject.Inject

/** Finds the pictures for the page strip. */
class PageThumbnails @Inject constructor(
	private val pageLoader: PageLoader,
	@PageCache private val pagesCache: LocalStorageCache,
) {

	/**
	 * Goes through the reader's own page loader, so a page is never downloaded twice.
	 *
	 * @return null when the page would have to be downloaded and preloading is not allowed, as on a metered network
	 */
	suspend fun find(page: MangaPage): Uri? = withContext(Dispatchers.Default) {
		runCatchingCancellable {
			if (page.source == LocalMangaSource || pageLoader.isPrefetchApplicable()) {
				pageLoader.loadPage(page, force = false)
			} else {
				// Asking for the full address can need the network, so only addresses that are known already are tried
				pageLoader.findRequested(page) ?: pagesCache[page.url]?.toUri()
			}
		}.getOrNull()
	}
}
