package io.github.sanketdebnath.engawa.list.ui.preview

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.R

class PreviewReadLabelTest {

	private fun footer(currentChapter: Int, isIncognito: Boolean = false) = PreviewViewModel.FooterInfo(
		currentChapter = currentChapter,
		totalChapters = 3,
		isIncognito = isIncognito,
		percent = 0f,
	)

	@Test
	fun labelFollowsHistory() {
		assertEquals(R.string.loading_, previewReadLabel(null, isLoadEnded = false))
		assertEquals(R.string.read, previewReadLabel(null, isLoadEnded = true))
		assertEquals(R.string.read, previewReadLabel(footer(-1), isLoadEnded = true))
		assertEquals(R.string._continue, previewReadLabel(footer(0), isLoadEnded = true))
		assertEquals(R.string.incognito, previewReadLabel(footer(0, isIncognito = true), isLoadEnded = true))
	}
}
