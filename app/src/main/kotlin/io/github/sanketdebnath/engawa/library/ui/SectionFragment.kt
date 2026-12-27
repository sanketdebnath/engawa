package io.github.sanketdebnath.engawa.library.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseActivityEntryPoint
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.compose.LocalMainBarHider
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.ext.EventFlow
import io.github.sanketdebnath.engawa.main.ui.MainViewModel
import io.github.sanketdebnath.engawa.main.ui.owners.LibraryHost
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_app_update
import io.github.sanketdebnath.engawa.ui.resources.ic_incognito
import javax.inject.Inject

/** A main section drawn in Compose, with its own header. */
abstract class SectionFragment : Fragment(), HeaderListener {

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var imageLoader: ImageLoader

	protected lateinit var exceptionResolver: ExceptionResolver
		private set

	/** Only for use where [libraryHost] is set, because creating it starts update checks. */
	protected val mainViewModel by activityViewModels<MainViewModel>()

	/** Emits when the open section is tapped again. */
	protected val scrollToStartRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

	protected val libraryHost: LibraryHost?
		get() = activity as? LibraryHost

	@Composable
	protected abstract fun Section()

	override fun onAttach(context: Context) {
		super.onAttach(context)
		exceptionResolver = EntryPointAccessors.fromApplication<BaseActivityEntryPoint>(context)
			.exceptionResolverFactory
			.create(this)
	}

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
		ComposeView(inflater.context).apply {
			setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
			val hideMainBar = libraryHost?.let { host ->
				{ isHidden: Boolean -> host.setMainBarScrolledAway(isHidden && !settings.isNavBarPinned) }
			}
			setContent {
				CompositionLocalProvider(LocalMainBarHider provides hideMainBar) {
					EngawaTheme(imageLoader, libraryHost?.glassState) { Section() }
				}
			}
		}

	override fun onResume() {
		super.onResume()
		// The bar can have been pinned in settings since
		libraryHost?.setMainBarScrolledAway(false)
	}

	override fun onDestroyView() {
		libraryHost?.setMainBarVisible(true)
		super.onDestroyView()
	}

	fun scrollToStart() {
		scrollToStartRequests.tryEmit(Unit)
	}

	override fun onSearchClick() {
		libraryHost?.openSearch()
	}

	override fun onSettingsClick() = router.openSettings()

	override fun onGridToggle() {
		settings.isLibraryGrid = !settings.isLibraryGrid
	}

	@Composable
	protected fun isGridState(): State<Boolean> = remember {
		settings.observeAsFlow(AppSettings.KEY_LIBRARY_GRID) { isLibraryGrid }
	}.collectAsStateWithLifecycle(settings.isLibraryGrid)

	/** Menu entries that every main section ends with. */
	@Composable
	protected fun commonMenu(): List<LibraryMenuItem> {
		if (libraryHost == null) {
			// The main view model starts update checks, so other screens must not create one
			return emptyList()
		}
		val isIncognito by mainViewModel.isIncognitoModeEnabled.collectAsStateWithLifecycle()
		val update by mainViewModel.appUpdate.collectAsStateWithLifecycle()
		return listOfNotNull(
			LibraryMenuItem(stringResource(R.string.incognito_mode), Res.drawable.ic_incognito, isIncognito) {
				mainViewModel.setIncognitoMode(!isIncognito)
			},
			update?.let {
				LibraryMenuItem(stringResource(R.string.deck_app_update), Res.drawable.ic_app_update) {
					router.openAppUpdate()
				}
			},
		)
	}

	/** Shows errors and undoable actions as snackbars. */
	@Composable
	protected fun EventEffects(onError: EventFlow<Throwable>, onActionDone: EventFlow<ReversibleAction>) {
		LaunchedEffect(onError, onActionDone) {
			val hostView = requireView()
			val errorObserver = SnackbarErrorObserver(hostView, this@SectionFragment, exceptionResolver, null)
			val actionObserver = ReversibleActionObserver(hostView)
			launch { onError.filterNotNull().collect { it.consume(errorObserver) } }
			launch { onActionDone.filterNotNull().collect { it.consume(actionObserver) } }
		}
	}
}
