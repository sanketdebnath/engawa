package org.koitharu.kotatsu.widget.recent

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppWidgetConfig
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.favourites.domain.model.Cover
import org.koitharu.kotatsu.history.data.HistoryRepository
import org.koitharu.kotatsu.widget.WIDGET_PREVIEW_COVERS
import org.koitharu.kotatsu.widget.WidgetConfigScreen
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
			val covers by produceState(emptyList<Cover>()) {
				value = historyRepository.getList(0, WIDGET_PREVIEW_COVERS).map { Cover(it.coverUrl, it.source.name) }
			}
			WidgetConfigScreen(
				title = stringResource(R.string.widget_recent_setup),
				name = null,
				covers = covers,
				hasBackground = hasBackground,
				onBackgroundChange = { hasBackground = it },
				onBack = { dispatchNavigateUp() },
				onDone = { save(hasBackground) },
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
