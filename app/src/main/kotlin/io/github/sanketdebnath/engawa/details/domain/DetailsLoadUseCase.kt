package io.github.sanketdebnath.engawa.details.domain

import android.text.Html
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.core.text.getSpans
import androidx.core.text.parseAsHtml
import coil3.request.CachePolicy
import io.github.sanketdebnath.engawa.core.nav.MangaIntent
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.parser.CachingMangaRepository
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaLinkResolver
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.util.ext.sanitize
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import io.github.sanketdebnath.engawa.explore.domain.RecoverMangaUseCase
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.runInterruptible
import org.koitharu.kotatsu.parsers.exception.NotFoundException
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.nullIfEmpty
import javax.inject.Inject

class DetailsLoadUseCase @Inject constructor(
	private val mangaDataRepository: MangaDataRepository,
	localMangaRepository: LocalMangaRepository,
	private val mangaRepositoryFactory: MangaRepository.Factory,
	private val recoverUseCase: RecoverMangaUseCase,
	private val imageGetter: Html.ImageGetter,
	networkState: NetworkState,
	private val linkResolver: MangaLinkResolver,
) {

	private val loader = DetailsLoader(
		mangaDataRepository = mangaDataRepository,
		localMangaRepository = localMangaRepository,
		fetch = ::getDetails,
		parseHtml = ::parseHtml,
		isOffline = networkState::isOfflineOrRestricted,
	)

	operator fun invoke(intent: MangaIntent, force: Boolean): Flow<MangaDetails> = flow {
		val manga = requireNotNull(resolve(intent)) {
			"Cannot resolve intent $intent"
		}
		emitAll(loader(manga, force))
	}.flowOn(Dispatchers.Default)

	private suspend fun resolve(intent: MangaIntent): Manga? = when {
		intent.manga != null -> intent.manga
		intent.mangaId != 0L -> mangaDataRepository.findMangaById(intent.mangaId, withChapters = true)
		intent.uri != null -> linkResolver.resolve(intent.uri)
		else -> null
	}

	private suspend fun getDetails(seed: Manga, force: Boolean): Manga {
		val repository = mangaRepositoryFactory.create(seed.source)
		return try {
			if (repository is CachingMangaRepository) {
				repository.getDetails(seed, if (force) CachePolicy.WRITE_ONLY else CachePolicy.ENABLED)
			} else {
				repository.getDetails(seed)
			}
		} catch (e: NotFoundException) {
			recoverUseCase(seed) ?: throw e
		}
	}

	private suspend fun parseHtml(html: String, withImages: Boolean): CharSequence? = if (withImages) {
		runInterruptible(Dispatchers.IO) {
			html.parseAsHtml(imageGetter = imageGetter)
		}.filterSpans()
	} else {
		runInterruptible(Dispatchers.Default) {
			html.parseAsHtml()
		}.filterSpans().sanitize()
	}.trim().nullIfEmpty()

	private fun Spanned.filterSpans(): Spanned {
		val spannable = SpannableString.valueOf(this)
		val spans = spannable.getSpans<ForegroundColorSpan>()
		for (span in spans) {
			spannable.removeSpan(span)
		}
		return spannable
	}
}
