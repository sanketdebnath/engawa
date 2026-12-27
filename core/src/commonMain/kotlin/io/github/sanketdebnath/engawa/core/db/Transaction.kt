package io.github.sanketdebnath.engawa.core.db

/**
 * Runs [block] as a whole or not at all. A transaction inside another one becomes a part of it.
 *
 * Android talks to its own SQLite, where Room needs another call than with the SQLite that desktop brings along.
 */
expect suspend fun <R> MangaDatabase.inTransaction(block: suspend () -> R): R
