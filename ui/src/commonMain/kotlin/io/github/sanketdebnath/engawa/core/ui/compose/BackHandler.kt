package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable

/** Runs [onBack] on the back gesture of Android and on Escape elsewhere. The last one shown goes first. */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)
