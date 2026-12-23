package org.koitharu.kotatsu.list.ui.preview

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.R

class PreviewReadLabelTest {

	private fun footer(currentChapter: Int, isIncognito: Boolean = false) = PreviewViewModel.FooterInfo(
		currentChapter = currentChapter,
		totalChapters = 3,
		isIncognito = isIncognito,
		percent = 0f,
	)

	@Test
	fun labelFollowsHistory() {
		assertEquals(R.string.loading_, previewReadLabel(null))
		assertEquals(R.string.read, previewReadLabel(footer(-1)))
		assertEquals(R.string._continue, previewReadLabel(footer(0)))
		assertEquals(R.string.incognito, previewReadLabel(footer(0, isIncognito = true)))
	}
}
