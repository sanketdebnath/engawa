package io.github.sanketdebnath.engawa.stats.domain

import dagger.hilt.android.ViewModelLifecycle
import dagger.hilt.android.scopes.ViewModelScoped
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.RetainedLifecycleCoroutineScope
import javax.inject.Inject

/** Lives as long as the view model of the reader. */
@ViewModelScoped
class ReaderStatsCollector @Inject constructor(
	db: MangaDatabase,
	settings: AppSettings,
	lifecycle: ViewModelLifecycle,
) : StatsCollector(db, RetainedLifecycleCoroutineScope(lifecycle), { settings.isStatsEnabled })
