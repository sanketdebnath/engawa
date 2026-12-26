package io.github.sanketdebnath.engawa.settings.compose

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import coil3.ImageLoader
import dagger.hilt.android.EntryPointAccessors
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseActivityEntryPoint
import io.github.sanketdebnath.engawa.core.ui.compose.BottomActions
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.compose.FadeBehindButtons
import io.github.sanketdebnath.engawa.core.ui.compose.shrinkToFit
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.settings.SettingsActivity
import javax.inject.Inject

/** A page of settings drawn in Compose, with its own header. */
abstract class SettingsPageFragment(@StringRes private val titleId: Int) : Fragment() {

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var imageLoader: ImageLoader

	protected lateinit var exceptionResolver: ExceptionResolver
		private set

	/** For writing settings that [AppSettings] can only read. */
	protected val prefs: SharedPreferences by lazy {
		PreferenceManager.getDefaultSharedPreferences(requireContext())
	}

	protected val snackbarHost: View
		get() = requireView()

	/** False for a page with a lazy list of its own, which then also sets its own margins. */
	protected open val isScrollable = true

	@Composable
	protected abstract fun ColumnScope.Page()

	@Composable
	protected open fun title(): String = stringResource(titleId)

	/** The buttons of a form, which stay at the bottom while the page scrolls. */
	protected open val bottomActions: (@Composable RowScope.() -> Unit)? = null

	/** Buttons at the end of the header. */
	@Composable
	protected open fun Actions() = Unit

	override fun onAttach(context: Context) {
		super.onAttach(context)
		exceptionResolver = EntryPointAccessors.fromApplication<BaseActivityEntryPoint>(context)
			.exceptionResolverFactory
			.create(this)
	}

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
		val focusedKey = arguments?.getString(SettingsActivity.ARG_PREF_KEY)
		return ComposeView(inflater.context).apply {
			setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
			setContent {
				EngawaTheme(imageLoader) {
					CompositionLocalProvider(LocalFocusedSetting provides focusedKey) {
						FadeBehindButtons { PageFrame() }
					}
				}
			}
		}
	}

	/** Follows one setting, also when something else changes it. */
	@Composable
	protected fun <T> settingOf(key: String, read: AppSettings.() -> T): T {
		val value by remember(key) { settings.observeAsFlow(key, read) }
			.collectAsStateWithLifecycle(remember(key) { settings.read() })
		return value
	}

	/** With two panes side by side, each one only touches one edge of the screen. */
	private fun screenEdges(): WindowInsetsSides = when {
		!hasTwoPanes() -> WindowInsetsSides.Horizontal
		id == R.id.container_master -> WindowInsetsSides.Start
		else -> WindowInsetsSides.End
	}

	private fun hasTwoPanes() = activity?.findViewById<View>(R.id.container_master) != null

	/** Beside the overview, only a subpage has something to go back to. The overview itself leaves the settings. */
	private fun canGoBack() = !hasTwoPanes() || id != R.id.container || parentFragmentManager.backStackEntryCount > 0

	@Composable
	private fun PageFrame() {
		Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
			Column(
				Modifier.windowInsetsPadding(
					WindowInsets.safeDrawing.only(WindowInsetsSides.Top + screenEdges()),
				),
			) {
				val canGoBack = remember { canGoBack() }
				Row(
					modifier = Modifier
						.heightIn(min = 56.dp)
						.padding(start = if (canGoBack) 8.dp else 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					if (canGoBack) {
						HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back)) {
							requireActivity().onBackPressedDispatcher.onBackPressed()
						}
					}
					Text(
						text = title(),
						modifier = Modifier
							.weight(1f)
							.semantics { heading() },
						style = MaterialTheme.typography.titleLarge,
						autoSize = shrinkToFit(MaterialTheme.typography.titleLarge, smallest = 18.dp),
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
					Actions()
				}
				if (!isScrollable) {
					Page()
					return@Column
				}
				// Only the bottom, the outer column already keeps clear of the sides
				val aboveNavigation = Modifier
					.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
				val actions = bottomActions
				Column(
					modifier = Modifier
						.weight(1f)
						.fillMaxWidth()
						.then(if (actions == null) Modifier.imePadding() else Modifier)
						.verticalScroll(rememberScrollState())
						.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
						.then(if (actions == null) aboveNavigation else Modifier),
					verticalArrangement = Arrangement.spacedBy(22.dp),
				) {
					Page()
				}
				if (actions != null) {
					BottomActions(
						modifier = Modifier
							.align(Alignment.CenterHorizontally)
							.imePadding()
							.then(aboveNavigation),
						content = actions,
					)
				}
			}
		}
	}
}
