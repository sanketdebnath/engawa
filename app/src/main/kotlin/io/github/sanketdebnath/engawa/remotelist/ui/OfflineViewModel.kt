package io.github.sanketdebnath.engawa.remotelist.ui

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import javax.inject.Inject

/** What a list that did not load can still offer without a connection. */
@HiltViewModel
class OfflineViewModel @Inject constructor(
	networkState: NetworkState,
	localMangaIndex: LocalMangaIndex,
) : BaseViewModel() {

	/** How many manga are saved on this device while there is no connection, or null while there is one. */
	val savedCount = networkState
		.map { isOnline -> if (isOnline) null else localMangaIndex.count() }
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(), null)
}
