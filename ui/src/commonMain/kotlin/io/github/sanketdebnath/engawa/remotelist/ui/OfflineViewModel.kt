package io.github.sanketdebnath.engawa.remotelist.ui

import androidx.lifecycle.viewModelScope
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus

/** What a list that did not load can still offer without a connection. */
open class OfflineViewModel(
	isOnline: Flow<Boolean>,
	localMangaIndex: LocalMangaIndex,
) : BaseViewModel() {

	/** How many manga are saved on this device while there is no connection, or null while there is one. */
	val savedCount = isOnline
		.map { if (it) null else localMangaIndex.count() }
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(), null)
}
