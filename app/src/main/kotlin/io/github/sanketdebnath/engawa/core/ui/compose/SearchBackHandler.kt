package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable

/**
 * Leaves a search on back, but only once the keyboard is closed. A handler that is switched on while someone types is
 * newer than the one of the keyboard, so it would be asked first and the text would be gone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchBackHandler(enabled: Boolean, onBack: () -> Unit) =
	BackHandler(enabled = enabled && !WindowInsets.isImeVisible, onBack = onBack)
