package io.github.sanketdebnath.engawa.list.ui.preview

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.core.text.getSpans
import androidx.core.text.parseAsHtml
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.model.getPreferredBranch
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.isReplacement
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress.Companion.PROGRESS_NONE
import javax.inject.Inject

@HiltViewModel
class PreviewViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val mangaListMapper: MangaListMapper,
	private val repositoryFactory: MangaRepository.Factory,
	private val historyRepository: HistoryRepository,
) : BaseViewModel() {

	val manga = MutableStateFlow(
		savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga,
	)

	val footer = combine(
		manga,
		historyRepository.observeOne(manga.value.id),
		manga.flatMapLatest { historyRepository.observeShouldSkip(it) }.distinctUntilChanged(),
	) { m, history, incognito ->
		if (m.chapters == null) {
			return@combine null
		}
		val b = m.getPreferredBranch(history)
		val chapters = m.getChapters(b)
		FooterInfo(
			percent = history?.percent ?: PROGRESS_NONE,
			currentChapter = history?.chapterId?.let {
				chapters.indexOfFirst { x -> x.id == it }
			} ?: -1,
			totalChapters = chapters.size,
			isIncognito = incognito,
		)
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, null)

	val description = manga
		.map { it.description.orEmpty() }
		.distinctUntilChanged()
		.map { it.parseAsHtml().filterSpans() }
		.combine(isLoading) { desc, loading ->
			if (loading) null else desc
		}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), null)

	val tagsChips = manga.map {
		mangaListMapper.mapTags(it.tags)
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, emptyList())

	/** Not the same as not loading, which is also true before the load has started. */
	val isLoadEnded = MutableStateFlow(false)

	init {
		launchLoadingJob(Dispatchers.Default) {
			try {
				val repo = repositoryFactory.create(manga.value.source)
				manga.value = repo.getDetails(manga.value)
			} finally {
				isLoadEnded.value = true
			}
		}
	}

	private fun Spanned.filterSpans(): CharSequence {
		val spannable = SpannableStringBuilder(this)
		val spans = spannable.getSpans<ForegroundColorSpan>()
		for (span in spans) {
			spannable.removeSpan(span)
		}
		// Pictures cannot be shown, and would leave their placeholder characters behind
		for (i in spannable.lastIndex downTo 0) {
			if (spannable[i].isReplacement()) {
				spannable.delete(i, i + 1)
			}
		}
		return spannable.trim()
	}

	data class FooterInfo(
		val currentChapter: Int,
		val totalChapters: Int,
		val isIncognito: Boolean,
		val percent: Float,
	) {

		fun isInProgress() = currentChapter >= 0
	}
}
