package io.github.sanketdebnath.engawa.widget.recent

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.executeBlocking
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.RoundedCornersTransformation
import dagger.Lazy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.AppWidgetConfig
import io.github.sanketdebnath.engawa.core.util.ext.getDrawableOrThrow
import io.github.sanketdebnath.engawa.core.util.ext.mangaExtra
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.replaceWith

class RecentListFactory(
	private val context: Context,
	private val historyRepository: Lazy<HistoryRepository>,
	private val mangaDataRepository: Lazy<MangaDataRepository>,
	private val coilLazy: Lazy<ImageLoader>,
	private val settings: AppSettings,
	private val config: AppWidgetConfig,
) : RemoteViewsService.RemoteViewsFactory {

	private val dataSet = ArrayList<Manga>()
	private val transformation = RoundedCornersTransformation(
		context.resources.getDimension(R.dimen.widget_recent_cover_radius),
	)
	private val coverSize = Size(
		context.resources.getDimensionPixelSize(R.dimen.widget_cover_width),
		context.resources.getDimensionPixelSize(R.dimen.widget_cover_height),
	)

	override fun onCreate() = Unit

	override fun getLoadingView() = null

	override fun getItemId(position: Int) = dataSet.getOrNull(position)?.id ?: 0L

	override fun onDataSetChanged() {
		// The system interrupts this thread when it is tired of waiting, which must not crash the app
		runCatching {
			if (settings.appPassword.isNullOrEmpty()) {
				runBlocking { historyRepository.get().getList(0, 10) }
			} else {
				emptyList()
			}
		}.onSuccess { dataSet.replaceWith(it) }
	}

	override fun hasStableIds() = true

	override fun getViewAt(position: Int): RemoteViews {
		val views = RemoteViews(context.packageName, R.layout.item_recent)
		val item = dataSet.getOrNull(position) ?: return views
		runCatching {
			coilLazy.get().executeBlocking(
				ImageRequest.Builder(context)
					.data(item.coverUrl)
					.size(coverSize)
					.mangaExtra(item)
					.transformations(transformation)
					.build(),
			).getDrawableOrThrow().toBitmap()
		}.onSuccess { cover ->
			views.setImageViewBitmap(R.id.imageView_cover, cover)
		}.onFailure {
			views.setImageViewResource(R.id.imageView_cover, R.drawable.ic_placeholder)
		}
		// Without the text, a screen reader has only the cover
		views.setContentDescription(R.id.imageView_cover, if (config.hasBackground) null else item.title)
		views.setViewVisibility(R.id.layout_text, if (config.hasBackground) View.VISIBLE else View.GONE)
		views.setTextViewText(R.id.textView_title, item.title)
		val progress = runCatching { progressOf(item.id) }.getOrNull()
		views.setTextViewText(R.id.textView_progress, progress)
		views.setViewVisibility(R.id.textView_progress, if (progress == null) View.GONE else View.VISIBLE)
		val intent = Intent()
		intent.putExtra(AppRouter.KEY_ID, item.id)
		views.setOnClickFillInIntent(R.id.rootLayout, intent)
		views.setOnClickFillInIntent(R.id.button_continue, intent)
		return views
	}

	// Reads only the database: a widget must not start loading chapters from a source
	private fun progressOf(mangaId: Long): String? = runBlocking {
		val history = historyRepository.get().observeOne(mangaId).first() ?: return@runBlocking null
		val number = mangaDataRepository.get().findMangaById(mangaId, withChapters = true)
			?.chapters
			?.find { it.id == history.chapterId }
			?.numberString()
			?: return@runBlocking null
		context.getString(R.string.deck_position, context.getString(R.string.chapter_number, number), history.page + 1)
	}

	override fun getCount() = dataSet.size

	override fun getViewTypeCount() = 1

	override fun onDestroy() = Unit
}
