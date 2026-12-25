package io.github.sanketdebnath.engawa.widget.recent

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppWidgetConfig
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.widget.RecentPreview
import io.github.sanketdebnath.engawa.widget.WidgetConfigScreen
import javax.inject.Inject

@AndroidEntryPoint
class RecentWidgetConfigActivity : ComposeActivity() {

	@Inject
	lateinit var historyRepository: HistoryRepository

	private lateinit var config: AppWidgetConfig

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val appWidgetId = intent?.getIntExtra(
			AppWidgetManager.EXTRA_APPWIDGET_ID,
			AppWidgetManager.INVALID_APPWIDGET_ID,
		) ?: AppWidgetManager.INVALID_APPWIDGET_ID
		if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
			finishAfterTransition()
			return
		}
		config = AppWidgetConfig(this, RecentWidgetProvider::class.java, appWidgetId)
		setScreen {
			var hasBackground by rememberSaveable { mutableStateOf(config.hasBackground) }
			// Null while it loads, so that the history does not look empty for a moment
			val history by produceState<List<Manga>?>(null) { value = historyRepository.getList(0, 1) }
			WidgetConfigScreen(
				title = stringResource(R.string.widget_recent_setup),
				hasBackground = hasBackground,
				onBackgroundChange = { hasBackground = it },
				onBack = { dispatchNavigateUp() },
				onDone = { save(hasBackground) },
				preview = {
					val manga = history?.firstOrNull()
					if (manga != null) {
						RecentPreview(manga.title.takeIf { hasBackground }, Cover(manga.coverUrl, manga.source.name))
					} else if (history != null) {
						Text(stringResource(R.string.history_is_empty), Modifier.padding(vertical = 48.dp))
					}
				},
			)
		}
	}

	private fun save(hasBackground: Boolean) {
		config.hasBackground = hasBackground
		updateWidget()
		setResult(
			RESULT_OK,
			Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.widgetId),
		)
		finish()
	}

	private fun updateWidget() {
		val intent = Intent(this, RecentWidgetProvider::class.java)
		intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
		val ids = intArrayOf(config.widgetId)
		intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
		sendBroadcast(intent)
	}
}
