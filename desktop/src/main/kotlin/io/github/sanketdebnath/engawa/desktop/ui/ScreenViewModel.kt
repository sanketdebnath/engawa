package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** A view model that lives as long as its screen, as an activity's does. The window itself never goes away. */
@Composable
inline fun <reified T : ViewModel> screenViewModel(owner: Any, crossinline create: () -> T): T {
	val store = remember(owner) { ViewModelStore() }
	DisposableEffect(store) { onDispose { store.clear() } }
	return remember(store) {
		ViewModelProvider.create(store, viewModelFactory { initializer { create() } })[T::class]
	}
}
