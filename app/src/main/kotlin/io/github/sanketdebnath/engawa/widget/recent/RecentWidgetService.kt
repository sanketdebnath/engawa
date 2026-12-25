package io.github.sanketdebnath.engawa.widget.recent

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.widget.RemoteViewsService
import coil3.ImageLoader
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.AppWidgetConfig
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import javax.inject.Inject

@AndroidEntryPoint
class RecentWidgetService : RemoteViewsService() {

	// Lazy, because a service starts on the main thread, and these create the network client
	@Inject
	lateinit var historyRepository: Lazy<HistoryRepository>

	@Inject
	lateinit var mangaDataRepository: Lazy<MangaDataRepository>

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var coilLazy: Lazy<ImageLoader>

	override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
		val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
		val config = AppWidgetConfig(applicationContext, RecentWidgetProvider::class.java, widgetId)
		return RecentListFactory(applicationContext, historyRepository, mangaDataRepository, coilLazy, settings, config)
	}
}
