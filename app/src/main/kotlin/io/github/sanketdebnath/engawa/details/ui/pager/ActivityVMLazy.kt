package io.github.sanketdebnath.engawa.details.ui.pager

import android.app.Activity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import io.github.sanketdebnath.engawa.details.ui.DetailsActivity
import io.github.sanketdebnath.engawa.details.ui.DetailsHiltViewModel
import io.github.sanketdebnath.engawa.reader.ui.ReaderActivity
import io.github.sanketdebnath.engawa.reader.ui.ReaderHiltViewModel

/** The chapters sheet works on the state of the screen below it, which is the reader or the details. */
class ActivityVMLazy(
	private val fragment: Fragment,
) : Lazy<ChaptersPagesViewModel> {
	private var cached: ChaptersPagesViewModel? = null

	override val value: ChaptersPagesViewModel
		get() {
			val viewModel = cached
			return if (viewModel == null) {
				val activity = fragment.requireActivity()
				val vmClass = getViewModelClass(activity)
				ViewModelProvider.create(
					store = activity.viewModelStore,
					factory = activity.defaultViewModelProviderFactory,
					extras = activity.defaultViewModelCreationExtras,
				)[vmClass].also { cached = it }
			} else {
				viewModel
			}
		}

	override fun isInitialized(): Boolean = cached != null

	private fun getViewModelClass(activity: Activity) = when (activity) {
		is ReaderActivity -> ReaderHiltViewModel::class.java
		is DetailsActivity -> DetailsHiltViewModel::class.java
		else -> error("Wrong activity ${activity.javaClass.simpleName} for ${ChaptersPagesViewModel::class.java.simpleName}")
	}
}
