package io.github.sanketdebnath.engawa.widget.shelf

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import coil3.ImageLoader
import coil3.transform.RoundedCornersTransformation
import dagger.Lazy
import kotlinx.coroutines.runBlocking
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.AppWidgetConfig
import io.github.sanketdebnath.engawa.core.ui.image.TrimTransformation
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.widget.WidgetCovers
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.replaceWith

class ShelfListFactory(
	private val context: Context,
	private val favouritesRepository: FavouritesRepository,
	private val coilLazy: Lazy<ImageLoader>,
	private val settings: AppSettings,
	widgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {

	private val dataSet = ArrayList<Manga>()
	private val config = AppWidgetConfig(context, ShelfWidgetProvider::class.java, widgetId)
	private val covers = WidgetCovers(
		context,
		coilLazy,
		// Trimming after rounding would cut the corners off again
		TrimTransformation(),
		RoundedCornersTransformation(context.resources.getDimension(R.dimen.widget_shelf_cover_radius)),
	)

	override fun onCreate() = Unit

	override fun getLoadingView() = null

	override fun getItemId(position: Int) = dataSet.getOrNull(position)?.id ?: 0L

	override fun onDataSetChanged() {
		// The system interrupts this thread when it is tired of waiting, which must not crash the app
		runCatching {
			if (settings.appPassword.isNullOrEmpty()) {
				runBlocking {
					val category = config.categoryId
					if (category == 0L) {
						favouritesRepository.getAllManga()
					} else {
						favouritesRepository.getManga(category)
					}
				}
			} else {
				emptyList()
			}
		}.onSuccess { dataSet.replaceWith(it) }
		covers.onDataSetChanged()
	}

	override fun hasStableIds() = true

	override fun getViewAt(position: Int): RemoteViews {
		val views = RemoteViews(context.packageName, R.layout.item_shelf)
		val item = dataSet.getOrNull(position) ?: return views
		// Only the cover is drawn, so the title is what a screen reader has
		views.setContentDescription(R.id.rootLayout, item.title)
		val cover = covers.load(item)
		if (cover != null) {
			views.setImageViewBitmap(R.id.imageView_cover, cover)
		} else {
			views.setImageViewResource(R.id.imageView_cover, R.drawable.ic_placeholder)
		}
		val intent = Intent()
		intent.putExtra(AppRouter.KEY_ID, item.id)
		views.setOnClickFillInIntent(R.id.rootLayout, intent)
		return views
	}

	override fun getCount() = dataSet.size

	override fun getViewTypeCount() = 1

	override fun onDestroy() = Unit
}
