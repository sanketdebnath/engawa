package io.github.sanketdebnath.engawa.core.util.ext

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager

fun RecyclerView.removeItemDecoration(cls: Class<out RecyclerView.ItemDecoration>) {
	repeat(itemDecorationCount) { i ->
		if (cls.isInstance(getItemDecorationAt(i))) {
			removeItemDecorationAt(i)
			return
		}
	}
}

var RecyclerView.firstVisibleItemPosition: Int
	get() = (layoutManager as? LinearLayoutManager)?.findFirstVisibleItemPosition()
		?: RecyclerView.NO_POSITION
	set(value) {
		if (value != RecyclerView.NO_POSITION) {
			(layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(value, 0)
		}
	}

val RecyclerView.LayoutManager?.firstVisibleItemPosition
	get() = when (this) {
		is LinearLayoutManager -> findFirstVisibleItemPosition()
		is StaggeredGridLayoutManager -> findFirstVisibleItemPositions(null)[0]
		else -> 0
	}
