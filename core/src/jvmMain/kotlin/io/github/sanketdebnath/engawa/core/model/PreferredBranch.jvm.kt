package io.github.sanketdebnath.engawa.core.model

import java.util.Locale

internal actual fun preferredLocales(): List<Locale> = listOf(Locale.getDefault())
