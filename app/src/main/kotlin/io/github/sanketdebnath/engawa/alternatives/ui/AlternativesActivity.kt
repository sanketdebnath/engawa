package io.github.sanketdebnath.engawa.alternatives.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import org.koitharu.kotatsu.parsers.model.Manga

@AndroidEntryPoint
class AlternativesActivity : ComposeActivity(), AlternativesListener {

	private val viewModel by viewModels<AlternativesHiltViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val state by viewModel.state.collectAsStateWithLifecycle()
			AlternativesScreen(viewModel.manga, state, this)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
		viewModel.onMigrated.observeEvent(this) {
			Toast.makeText(this, R.string.migration_completed, Toast.LENGTH_SHORT).show()
			router.openDetails(it)
			finishAfterTransition()
		}
	}

	override fun isNsfwContent(): Flow<Boolean> = flowOf(viewModel.manga.isNsfw())

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onOpenDetails(manga: Manga) = router.openDetails(manga)

	override fun onSearchInSource(manga: Manga) = router.openSearch(manga.source, viewModel.manga.title)

	override fun onMove(target: Manga) = viewModel.migrate(target)

	override fun onSearchMore() = viewModel.continueSearch()

	override fun onRetry() = viewModel.retry()
}
