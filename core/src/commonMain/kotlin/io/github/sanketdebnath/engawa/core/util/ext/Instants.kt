package io.github.sanketdebnath.engawa.core.util.ext

import java.time.Instant

fun Long.toInstantOrNull(): Instant? = if (this == 0L) null else Instant.ofEpochMilli(this)
