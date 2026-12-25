package io.github.sanketdebnath.engawa.core.parser

import org.koitharu.kotatsu.parsers.DirectParsersAccess
import org.koitharu.kotatsu.parsers.ParsersBundle
import org.koitharu.kotatsu.parsers.core.ParsersBundleImpl

/**
 * The library also lets an app download newer parsers and run them without an update. Engawa never does:
 * that would let whoever publishes them run code on the device.
 */
@OptIn(DirectParsersAccess::class)
val builtInParsers: ParsersBundle = ParsersBundleImpl
