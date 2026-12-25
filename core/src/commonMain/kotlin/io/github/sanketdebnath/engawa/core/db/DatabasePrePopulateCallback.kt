package io.github.sanketdebnath.engawa.core.db

import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import org.koitharu.kotatsu.parsers.model.SortOrder

/** Gives a new database its first category, named [categoryTitle]. */
class DatabasePrePopulateCallback(private val categoryTitle: String) : RoomDatabase.Callback() {

	override fun onCreate(connection: SQLiteConnection) {
		connection.prepare(
			"INSERT INTO favourite_categories (created_at, sort_key, title, `order`, track, show_in_lib, deleted_at) VALUES (?, 1, ?, ?, 1, 1, 0)",
		).use { statement ->
			statement.bindLong(1, System.currentTimeMillis())
			statement.bindText(2, categoryTitle)
			statement.bindText(3, SortOrder.NEWEST.name)
			statement.step()
		}
	}
}
