package io.github.sanketdebnath.engawa.core.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import java.io.File

fun MangaDatabase(file: File, firstCategoryTitle: String): MangaDatabase = Room
	.databaseBuilder<MangaDatabase>(file.absolutePath)
	.setDriver(BundledSQLiteDriver())
	.setQueryCoroutineContext(Dispatchers.IO)
	.addCallback(DatabasePrePopulateCallback(firstCategoryTitle))
	.build()
