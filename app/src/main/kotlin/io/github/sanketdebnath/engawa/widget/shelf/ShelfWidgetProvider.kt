package io.github.sanketdebnath.engawa.widget.shelf

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.PendingIntentCompat
import androidx.core.net.toUri
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.ReaderIntent
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.AppWidgetConfig
import io.github.sanketdebnath.engawa.core.ui.BaseAppWidgetProvider
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.reader.ui.ReaderActivity
import javax.inject.Inject

@AndroidEntryPoint
class ShelfWidgetProvider : BaseAppWidgetProvider() {

	// Lazy, because a receiver runs on the main thread
	@Inject
	lateinit var favouritesRepository: Lazy<FavouritesRepository>

	@Inject
	lateinit var settings: AppSettings

	override fun onUpdate(
		context: Context,
		appWidgetManager: AppWidgetManager,
		appWidgetIds: IntArray
	) {
		super.onUpdate(context, appWidgetManager, appWidgetIds)
		appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.gridView)
	}

	override fun onUpdateWidget(context: Context, config: AppWidgetConfig): RemoteViews {
		val views = RemoteViews(context.packageName, R.layout.widget_shelf)
		if (!config.hasBackground) {
			views.setInt(R.id.widget_root, "setBackgroundColor", Color.TRANSPARENT)
		} else {
			views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.bg_appwidget_root)
		}
		views.setTextViewText(R.id.textView_category, nameOf(config.categoryId) ?: context.getString(R.string.all_favourites))
		views.setViewVisibility(R.id.textView_category, if (config.hasBackground) View.VISIBLE else View.GONE)
		val adapter = Intent(context, ShelfWidgetService::class.java)
		adapter.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.widgetId)
		adapter.data = adapter.toUri(Intent.URI_INTENT_SCHEME).toUri()
		views.setRemoteAdapter(R.id.gridView, adapter)
		val intent = Intent(context, ReaderActivity::class.java)
		intent.action = ReaderIntent.ACTION_MANGA_READ
		views.setPendingIntentTemplate(
			R.id.gridView,
			PendingIntentCompat.getActivity(
				context,
				0,
				intent,
				PendingIntent.FLAG_UPDATE_CURRENT,
				true,
			),
		)
		views.setEmptyView(R.id.gridView, R.id.textView_holder)
		return views
	}

	/** Null for all favourites. A locked app must not show the name of a category on the home screen. */
	private fun nameOf(categoryId: Long): String? = if (categoryId == 0L || !settings.appPassword.isNullOrEmpty()) {
		null
	} else {
		runCatching {
			runBlocking(Dispatchers.Default) { favouritesRepository.get().getCategory(categoryId).title }
		}.getOrNull()
	}
}
