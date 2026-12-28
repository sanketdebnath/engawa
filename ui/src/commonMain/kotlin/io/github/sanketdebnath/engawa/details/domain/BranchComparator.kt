package io.github.sanketdebnath.engawa.details.domain

import io.github.sanketdebnath.engawa.core.util.LocaleStringComparator
import io.github.sanketdebnath.engawa.details.ui.model.MangaBranch

class BranchComparator : Comparator<MangaBranch> {

	private val delegate = LocaleStringComparator()

	override fun compare(o1: MangaBranch, o2: MangaBranch): Int = delegate.compare(o1.name, o2.name)
}
