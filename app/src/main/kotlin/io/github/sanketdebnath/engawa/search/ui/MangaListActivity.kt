package io.github.sanketdebnath.engawa.search.ui

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableMangaListFilter
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.BaseActivity
import io.github.sanketdebnath.engawa.core.util.ext.consumeSystemBarsInsets
import io.github.sanketdebnath.engawa.core.util.ext.end
import io.github.sanketdebnath.engawa.core.util.ext.getParcelableExtraCompat
import io.github.sanketdebnath.engawa.core.util.ext.getSerializableExtraCompat
import io.github.sanketdebnath.engawa.databinding.ActivityMangaListBinding
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.sheet.FilterSheetFragment
import io.github.sanketdebnath.engawa.library.ui.LocalDeckFragment
import io.github.sanketdebnath.engawa.list.ui.preview.PreviewFragment
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListFragment

@AndroidEntryPoint
class MangaListActivity : BaseActivity<ActivityMangaListBinding>(), FilterCoordinator.Owner {

	override val filterCoordinator: FilterCoordinator
		get() = checkNotNull(findFilterOwner()) {
			"Cannot find FilterCoordinator.Owner fragment in ${supportFragmentManager.fragments}"
		}.filterCoordinator

	/** Whether the filter is open beside the list, so that nothing else has to offer it. */
	var isFilterBeside by mutableStateOf(false)
		private set

	/** Tablets have none: the list shows the manga in front beside itself, and the filter opens as a sheet. */
	val hasSideCard: Boolean
		get() = viewBinding.containerSide != null

	private lateinit var source: MangaSource

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(ActivityMangaListBinding.inflate(layoutInflater))
		// The margins of the card already keep it clear of the system bars
		viewBinding.cardSide?.let { card ->
			ViewCompat.setOnApplyWindowInsetsListener(card) { _, _ -> WindowInsetsCompat.CONSUMED }
		}
		val filter = intent.getParcelableExtraCompat<ParcelableMangaListFilter>(AppRouter.KEY_FILTER)?.filter
		val sortOrder = intent.getSerializableExtraCompat<SortOrder>(AppRouter.KEY_SORT_ORDER)
		source = MangaSource(intent.getStringExtra(AppRouter.KEY_SOURCE))
		title = source.getTitle(this)
		initList(source, filter, sortOrder)
	}

	override fun isNsfwContent(): Flow<Boolean> = flowOf(source.isNsfw())

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val card = viewBinding.cardSide ?: return insets
		val barsInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
		card.updateLayoutParams<ViewGroup.MarginLayoutParams> {
			marginEnd = barsInsets.end(v) + resources.getDimensionPixelOffset(R.dimen.side_card_offset)
			topMargin = barsInsets.top + resources.getDimensionPixelOffset(R.dimen.grid_spacing_outer_double)
			bottomMargin = barsInsets.bottom + resources.getDimensionPixelOffset(R.dimen.side_card_offset)
		}
		// The list ends where the card starts, so the bar at the end of the screen is not beside it
		return insets.consumeSystemBarsInsets(v, end = true)
	}

	/** Shows [manga] beside the list. Returns false where there is no room for it. */
	fun showPreview(manga: Manga): Boolean = setSideFragment(
		PreviewFragment::class.java,
		bundleOf(AppRouter.KEY_MANGA to ParcelableManga(manga)),
	)

	/** Puts the filter beside the list. Returns false where there is no room for it. */
	fun hidePreview(): Boolean = setSideFragment(FilterSheetFragment::class.java, null)

	private fun initList(source: MangaSource, filter: MangaListFilter?, sortOrder: SortOrder?) {
		if (findFilterOwner() != null) {
			initSidePane()
			return
		}
		val fragment = if (source == LocalMangaSource) {
			LocalDeckFragment()
		} else {
			RemoteListFragment.newInstance(source)
		}
		supportFragmentManager.commit {
			setReorderingAllowed(true)
			replace(R.id.container, fragment)
			runOnCommit {
				initSidePane()
				if (sortOrder != null) {
					fragment.filterCoordinator.setSortOrder(sortOrder)
				}
				if (filter != null) {
					fragment.filterCoordinator.setAdjusted(filter)
				}
			}
		}
	}

	private fun initSidePane() {
		val sideFragment = supportFragmentManager.findFragmentById(R.id.container_side)
		if (sideFragment == null) {
			hidePreview()
		} else {
			// The fragment is restored after a rotation, also into a window that has no room for it
			isFilterBeside = viewBinding.containerSide != null && sideFragment is FilterSheetFragment
		}
	}

	private fun findFilterOwner(): FilterCoordinator.Owner? {
		return supportFragmentManager.findFragmentById(R.id.container) as? FilterCoordinator.Owner
	}

	private fun setSideFragment(cls: Class<out Fragment>, args: Bundle?): Boolean {
		if (viewBinding.containerSide == null) {
			return false
		}
		supportFragmentManager.commit {
			setReorderingAllowed(true)
			replace(R.id.container_side, cls, args)
		}
		isFilterBeside = cls == FilterSheetFragment::class.java
		return true
	}
}
