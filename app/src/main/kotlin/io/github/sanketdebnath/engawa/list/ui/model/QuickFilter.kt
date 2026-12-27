package io.github.sanketdebnath.engawa.list.ui.model

import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView

data class QuickFilter(
	val items: List<ChipsView.ChipModel>,
) : ListModel
