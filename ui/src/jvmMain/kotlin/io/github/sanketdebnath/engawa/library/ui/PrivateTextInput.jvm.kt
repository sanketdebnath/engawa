package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Composable

/** A real keyboard learns nothing. */
@Composable
actual fun PrivateTextInput(isPrivate: Boolean, content: @Composable () -> Unit) = content()
