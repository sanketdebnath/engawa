package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.ui.text.AnnotatedString

/** Keeps only links to websites, because descriptions come from the sources. */
expect fun CharSequence.withSafeLinks(onClick: (String) -> Unit): AnnotatedString
