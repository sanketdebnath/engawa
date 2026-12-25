package io.github.sanketdebnath.engawa.widget.shelf

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.prefs.AppWidgetConfig
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.widget.ShelfPreview
import io.github.sanketdebnath.engawa.widget.WidgetConfigScreen
import io.github.sanketdebnath.engawa.widget.shelf.model.CategoryItem

@AndroidEntryPoint
class ShelfWidgetConfigActivity : ComposeActivity() {

	private val viewModel by viewModels<ShelfConfigViewModel>()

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
		config = AppWidgetConfig(this, ShelfWidgetProvider::class.java, appWidgetId)
		viewModel.checkedId = config.categoryId
		setScreen {
			val categories by viewModel.content.collectAsStateWithLifecycle()
			var hasBackground by rememberSaveable { mutableStateOf(config.hasBackground) }
			val covers by viewModel.covers.collectAsStateWithLifecycle()
			WidgetConfigScreen(
				title = stringResource(R.string.widget_shelf_setup),
				hasBackground = hasBackground,
				onBackgroundChange = { hasBackground = it },
				onBack = { dispatchNavigateUp() },
				onDone = { save(hasBackground) },
				preview = {
					val name = categories.find { it.isSelected }?.name ?: stringResource(R.string.all_favourites)
					ShelfPreview(name.takeIf { hasBackground }, covers)
				},
			) {
				CategoryChoice(categories)
			}
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}

	@Composable
	private fun CategoryChoice(categories: List<CategoryItem>) {
		Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.show))
			FlowRow(
				modifier = Modifier.selectableGroup(),
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				categories.forEach { item ->
					ChoiceChip(
						title = item.name ?: stringResource(R.string.all_favourites),
						isSelected = item.isSelected,
						onClick = { viewModel.checkedId = item.id },
					)
				}
			}
		}
	}

	private fun save(hasBackground: Boolean) {
		config.categoryId = viewModel.checkedId
		config.hasBackground = hasBackground
		updateWidget()
		setResult(
			RESULT_OK,
			Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.widgetId),
		)
		finish()
	}

	private fun updateWidget() {
		val intent = Intent(this, ShelfWidgetProvider::class.java)
		intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
		val ids = intArrayOf(config.widgetId)
		intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
		sendBroadcast(intent)
	}
}
