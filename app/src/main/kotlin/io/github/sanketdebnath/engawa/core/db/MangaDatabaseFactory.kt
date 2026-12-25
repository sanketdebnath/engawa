package io.github.sanketdebnath.engawa.core.db

import android.content.Context
import androidx.room.InvalidationTracker
import androidx.room.Room
import androidx.room.migration.Migration
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.db.migrations.Migration10To11
import io.github.sanketdebnath.engawa.core.db.migrations.Migration11To12
import io.github.sanketdebnath.engawa.core.db.migrations.Migration12To13
import io.github.sanketdebnath.engawa.core.db.migrations.Migration13To14
import io.github.sanketdebnath.engawa.core.db.migrations.Migration14To15
import io.github.sanketdebnath.engawa.core.db.migrations.Migration15To16
import io.github.sanketdebnath.engawa.core.db.migrations.Migration16To17
import io.github.sanketdebnath.engawa.core.db.migrations.Migration17To18
import io.github.sanketdebnath.engawa.core.db.migrations.Migration18To19
import io.github.sanketdebnath.engawa.core.db.migrations.Migration19To20
import io.github.sanketdebnath.engawa.core.db.migrations.Migration1To2
import io.github.sanketdebnath.engawa.core.db.migrations.Migration20To21
import io.github.sanketdebnath.engawa.core.db.migrations.Migration21To22
import io.github.sanketdebnath.engawa.core.db.migrations.Migration22To23
import io.github.sanketdebnath.engawa.core.db.migrations.Migration23To24
import io.github.sanketdebnath.engawa.core.db.migrations.Migration24To23
import io.github.sanketdebnath.engawa.core.db.migrations.Migration24To25
import io.github.sanketdebnath.engawa.core.db.migrations.Migration25To26
import io.github.sanketdebnath.engawa.core.db.migrations.Migration26To27
import io.github.sanketdebnath.engawa.core.db.migrations.Migration2To3
import io.github.sanketdebnath.engawa.core.db.migrations.Migration3To4
import io.github.sanketdebnath.engawa.core.db.migrations.Migration4To5
import io.github.sanketdebnath.engawa.core.db.migrations.Migration5To6
import io.github.sanketdebnath.engawa.core.db.migrations.Migration6To7
import io.github.sanketdebnath.engawa.core.db.migrations.Migration7To8
import io.github.sanketdebnath.engawa.core.db.migrations.Migration8To9
import io.github.sanketdebnath.engawa.core.db.migrations.Migration9To10
import io.github.sanketdebnath.engawa.core.util.ext.processLifecycleScope

fun getDatabaseMigrations(context: Context): Array<Migration> = arrayOf(
	Migration1To2(),
	Migration2To3(),
	Migration3To4(),
	Migration4To5(),
	Migration5To6(),
	Migration6To7(),
	Migration7To8(),
	Migration8To9(),
	Migration9To10(),
	Migration10To11(),
	Migration11To12(),
	Migration12To13(),
	Migration13To14(),
	Migration14To15(),
	Migration15To16(),
	Migration16To17(context),
	Migration17To18(),
	Migration18To19(),
	Migration19To20(),
	Migration20To21(),
	Migration21To22(),
	Migration22To23(),
	Migration23To24(),
	Migration24To23(),
	Migration24To25(),
	Migration25To26(),
	Migration26To27(),
)

fun MangaDatabase(context: Context): MangaDatabase = Room
	.databaseBuilder(context, MangaDatabase::class.java, "kotatsu-db")
	.addMigrations(*getDatabaseMigrations(context))
	.addCallback(DatabasePrePopulateCallback(context.getString(R.string.read_later)))
	.build()

fun InvalidationTracker.removeObserverAsync(observer: InvalidationTracker.Observer) {
	val scope = processLifecycleScope
	if (scope.isActive) {
		processLifecycleScope.launch(Dispatchers.Default, CoroutineStart.ATOMIC) {
			removeObserver(observer)
		}
	}
}
