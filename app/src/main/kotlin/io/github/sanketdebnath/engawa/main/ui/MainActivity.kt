package io.github.sanketdebnath.engawa.main.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.backups.ui.periodical.PeriodicalBackupService
import io.github.sanketdebnath.engawa.browser.AdListUpdateService
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.NavItem
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseActivity
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.compose.isGlassSupported
import io.github.sanketdebnath.engawa.core.util.ext.consume
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.databinding.ActivityMainBinding
import io.github.sanketdebnath.engawa.details.service.MangaPrefetchService
import io.github.sanketdebnath.engawa.library.ui.DeckCardHiltViewModel
import io.github.sanketdebnath.engawa.local.ui.LocalIndexUpdateService
import io.github.sanketdebnath.engawa.local.ui.LocalStorageCleanupWorker
import io.github.sanketdebnath.engawa.main.ui.owners.BottomNavOwner
import io.github.sanketdebnath.engawa.main.ui.owners.LibraryHost
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchOverlay
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchSuggestionHiltViewModel
import javax.inject.Inject

private const val STATE_SEARCH_OPEN = "search_open"

@AndroidEntryPoint
class MainActivity : BaseActivity<ActivityMainBinding>(), BottomNavOwner, LibraryHost {

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var imageLoader: ImageLoader

	private val viewModel by viewModels<MainViewModel>()
	private val searchViewModel by viewModels<SearchSuggestionHiltViewModel>()
	private val searchCardViewModel by viewModels<DeckCardHiltViewModel>()
	private lateinit var navigationDelegate: MainNavigationDelegate
	private var isSearchOpen by mutableStateOf(false)

	override val bottomNav: View?
		get() = viewBinding.mainBar

	private var mainBarState by mutableStateOf(MainBarState())

	override var glassState by mutableStateOf<HazeState?>(null)
		private set

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(ActivityMainBinding.inflate(layoutInflater))
		navigationDelegate = MainNavigationDelegate(supportFragmentManager, settings) {
			mainBarState = mainBarState.copy(selected = it)
		}
		ViewCompat.setOnApplyWindowInsetsListener(viewBinding.container, ::sectionInsets)
		initNavigation()
		initSearch(isOpen = savedInstanceState?.getBoolean(STATE_SEARCH_OPEN) == true)
		// The callback added last goes first
		onBackPressedDispatcher.addCallback(ExitCallback(this, viewBinding.container))
		onBackPressedDispatcher.addCallback(navigationDelegate)

		if (savedInstanceState == null) {
			onFirstStart()
		}

		viewModel.onOpenReader.observeEvent(this) { router.openReader(it) }
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(viewBinding.container, null))
		searchViewModel.onError.observeEvent(this, SnackbarErrorObserver(viewBinding.searchOverlay, null))
		viewModel.feedCounter.observe(this) { mainBarState = mainBarState.copy(feedCount = it) }
		viewModel.onFirstStart.observeEvent(this) { router.showWelcomeSheet() }
	}

	override fun onStart() {
		super.onStart()
		// The sections can change in settings, where fragments here cannot be replaced yet
		navigationDelegate.ensureSection()
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putBoolean(STATE_SEARCH_OPEN, isSearchOpen)
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val barsInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
		viewBinding.mainBar?.updatePadding(
			left = barsInsets.left,
			right = barsInsets.right,
			bottom = barsInsets.bottom + resources.getDimensionPixelOffset(R.dimen.main_bar_margin),
		)
		return insets
	}

	/** The bar floats over the sections, so each of them has to leave room for it. The rail stands beside them. */
	private fun sectionInsets(container: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val typeMask = WindowInsetsCompat.Type.systemBars()
		if (viewBinding.mainBar == null) {
			return insets.consume(container, typeMask or WindowInsetsCompat.Type.displayCutout(), start = true)
		}
		val barSpace = resources.getDimensionPixelOffset(R.dimen.main_bar_space)
		return WindowInsetsCompat.Builder(insets)
			.setInsets(typeMask, Insets.add(insets.getInsets(typeMask), Insets.of(0, 0, 0, barSpace)))
			.build()
	}

	override fun openSearch() {
		isSearchOpen = true
	}

	override val hasRail: Boolean
		get() = viewBinding.mainRail != null

	override fun openExplore() {
		if (!navigationDelegate.open(NavItem.EXPLORE)) {
			router.openSourcesCatalog()
		}
	}

	override fun setMainBarVisible(isVisible: Boolean) {
		mainBarState = mainBarState.copy(isVisible = isVisible)
	}

	override fun setMainBarScrolledAway(isScrolledAway: Boolean) {
		mainBarState = mainBarState.copy(isScrolledAway = isScrolledAway)
	}

	private fun initSearch(isOpen: Boolean) {
		isSearchOpen = isOpen
		val searchRouter = router
		viewBinding.searchOverlay.setContent {
			LaunchedEffect(isSearchOpen) { setSectionsAccessible(!isSearchOpen) }
			if (isSearchOpen) {
				EngawaTheme(imageLoader) {
					SearchOverlay(searchViewModel, searchCardViewModel, searchRouter) { isSearchOpen = false }
				}
			}
		}
	}

	/** Search only covers the sections, so a screen reader would still find them behind it. */
	private fun setSectionsAccessible(isAccessible: Boolean) {
		val mode = if (isAccessible) {
			View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
		} else {
			View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
		}
		listOfNotNull(viewBinding.container, viewBinding.mainBar, viewBinding.mainRail).forEach {
			it.importantForAccessibility = mode
		}
	}

	private fun initNavigation() {
		settings.observeAsFlow(AppSettings.KEY_GLASS) { isGlassEnabled }
			.observe(this) { isEnabled -> glassState = if (isEnabled && isGlassSupported) HazeState() else null }
		settings.observe(AppSettings.KEY_TRACKER_ENABLED, AppSettings.KEY_SUGGESTIONS, AppSettings.KEY_NAV_MAIN)
			.observe(this) {
				mainBarState = mainBarState.copy(items = navigationDelegate.visibleItems())
				navigationDelegate.ensureSection()
			}
		viewBinding.mainBar?.setContent {
			EngawaTheme(imageLoader, glassState) {
				MainBar(mainBarState) { navigationDelegate.open(it) }
			}
		}
		viewBinding.mainRail?.setContent {
			val hasLabels by remember {
				settings.observeAsFlow(AppSettings.KEY_NAV_LABELS) { isNavLabelsVisible }
			}.collectAsStateWithLifecycle(settings.isNavLabelsVisible)
			val canContinue by viewModel.isResumeEnabled.collectAsStateWithLifecycle()
			EngawaTheme(imageLoader) {
				MainRail(
					state = mainBarState,
					hasLabels = hasLabels,
					onContinue = if (canContinue) viewModel::openLastReader else null,
				) { navigationDelegate.open(it) }
			}
		}
	}

	private fun onFirstStart() = try {
		lifecycleScope.launch(Dispatchers.Main) { // not a default `Main.immediate` dispatcher
			withContext(Dispatchers.Default) {
				LocalStorageCleanupWorker.enqueue(applicationContext)
			}
			val isWelcomeShown = viewModel.isSetupRequired.await()
			withResumed {
				MangaPrefetchService.prefetchLast(this@MainActivity)
				// Would cover the welcome page, which asks for it once it is closed
				if (!isWelcomeShown) {
					requestNotificationsPermission()
				}
				startService(Intent(this@MainActivity, LocalIndexUpdateService::class.java))
				startService(Intent(this@MainActivity, PeriodicalBackupService::class.java))
				if (settings.isAdBlockEnabled) {
					startService(Intent(this@MainActivity, AdListUpdateService::class.java))
				}
			}
		}
	} catch (e: IllegalStateException) {
		e.printStackTraceDebug()
	}

	fun requestNotificationsPermission() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(
				this,
				Manifest.permission.POST_NOTIFICATIONS,
			) != PERMISSION_GRANTED
		) {
			ActivityCompat.requestPermissions(
				this,
				arrayOf(Manifest.permission.POST_NOTIFICATIONS),
				1,
			)
		}
	}
}
