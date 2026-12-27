package io.github.sanketdebnath.engawa.core.db

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection

actual suspend fun <R> MangaDatabase.inTransaction(block: suspend () -> R): R =
	useWriterConnection { connection -> connection.immediateTransaction { block() } }
