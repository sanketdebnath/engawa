package org.koitharu.kotatsu.settings.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import org.koitharu.kotatsu.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.search.domain.MangaSearchRepository
import javax.inject.Inject

@HiltViewModel
class PrivacyViewModel @Inject constructor(
	searchRepository: MangaSearchRepository,
) : ViewModel() {

	/** Null until it is counted. It is counted again whenever the page comes back. */
	val searchCount: StateFlow<Int?> = flow<Int?> { emit(searchRepository.getSearchHistoryCount()) }
		.catch { it.printStackTraceDebug() }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)
}
