package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Keeps view models for as long as the caller is on the screen, as an activity does. */
@Composable
fun rememberViewModelStore(owner: Any): ViewModelStore {
	val store = remember(owner) { ViewModelStore() }
	DisposableEffect(store) { onDispose { store.clear() } }
	return store
}

inline fun <reified T : ViewModel> ViewModelStore.viewModel(key: String, crossinline create: () -> T): T =
	ViewModelProvider.create(this, viewModelFactory { initializer { create() } })[key, T::class]

/** A view model that lives as long as its screen. The window itself never goes away. */
@Composable
inline fun <reified T : ViewModel> screenViewModel(owner: Any, crossinline create: () -> T): T {
	val store = rememberViewModelStore(owner)
	return remember(store) { store.viewModel("screen", create) }
}
