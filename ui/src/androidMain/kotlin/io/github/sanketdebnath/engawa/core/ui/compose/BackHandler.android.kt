package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler as SystemBackHandler

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = SystemBackHandler(enabled, onBack)
