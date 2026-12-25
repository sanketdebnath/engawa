package io.github.sanketdebnath.engawa.settings.nav

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.NavItem
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ActivityRecreationHandle
import io.github.sanketdebnath.engawa.main.ui.MainActivity
import io.github.sanketdebnath.engawa.main.ui.MainNavigationDelegate
import org.koitharu.kotatsu.parsers.util.move
import javax.inject.Inject

@HiltViewModel
class NavConfigViewModel @Inject constructor(
	private val settings: AppSettings,
	private val activityRecreationHandle: ActivityRecreationHandle,
) : BaseViewModel() {

	private val mutableItems = MutableStateFlow(settings.mainNavItems)

	/** The sections of the bar, in their order. */
	val items: StateFlow<List<NavItem>> = mutableItems.asStateFlow()

	val maxCount = MainNavigationDelegate.MAX_ITEM_COUNT

	private var commitJob: Job? = null

	fun reorder(fromPos: Int, toPos: Int) {
		val current = mutableItems.value
		if (fromPos !in current.indices || toPos !in current.indices) {
			return
		}
		commit(current.toMutableList().apply { move(fromPos, toPos) })
	}

	fun addItem(item: NavItem) {
		val current = mutableItems.value
		if (current.size < maxCount && item !in current) {
			commit(current + item)
		}
	}

	fun removeItem(item: NavItem) = commit(withoutNavItem(mutableItems.value, item))

	fun getUnavailabilityHint(item: NavItem) = if (item.isAvailable(settings)) {
		0
	} else when (item) {
		NavItem.FEED -> R.string.check_for_new_chapters_disabled
		NavItem.SUGGESTIONS -> R.string.suggestions_unavailable_text
		else -> 0
	}

	private fun commit(value: List<NavItem>) {
		mutableItems.value = value
		val prevJob = commitJob
		commitJob = launchJob {
			prevJob?.cancelAndJoin()
			delay(500)
			settings.mainNavItems = value
			activityRecreationHandle.recreate(MainActivity::class.java)
		}
	}
}

/** The bar is never left empty. */
internal fun withoutNavItem(items: List<NavItem>, item: NavItem): List<NavItem> {
	return (items - item).ifEmpty { listOf(NavItem.EXPLORE) }
}
