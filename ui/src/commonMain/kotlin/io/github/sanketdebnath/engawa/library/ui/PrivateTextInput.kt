package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Composable

/** Asks the keyboard not to learn from what is typed in [content] while [isPrivate]. */
@Composable
expect fun PrivateTextInput(isPrivate: Boolean, content: @Composable () -> Unit)
