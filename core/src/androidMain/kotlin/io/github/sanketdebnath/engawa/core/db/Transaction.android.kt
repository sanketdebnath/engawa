package io.github.sanketdebnath.engawa.core.db

import androidx.room.withTransaction

actual suspend fun <R> MangaDatabase.inTransaction(block: suspend () -> R): R = withTransaction(block)
