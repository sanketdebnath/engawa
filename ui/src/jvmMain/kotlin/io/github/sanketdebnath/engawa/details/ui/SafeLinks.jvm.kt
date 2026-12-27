package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.ui.text.AnnotatedString

// ponytail: the desktop strips the HTML of descriptions, so their links are plain text until it parses them
actual fun CharSequence.withSafeLinks(onClick: (String) -> Unit) = AnnotatedString(toString())
