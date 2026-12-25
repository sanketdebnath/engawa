package io.github.sanketdebnath.engawa.explore.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExploreRulesTest {

	private val plain = SelectedSource(isPinned = false, isExternal = false, canRemove = true)
	private val external = SelectedSource(isPinned = true, isExternal = true, canRemove = true)

	@Test
	fun `one source has every action that applies to it`() {
		assertEquals(
			listOf(SourceAction.DISABLE, SourceAction.PIN, SourceAction.SHORTCUT, SourceAction.SETTINGS),
			sourceActions(listOf(plain)),
		)
	}

	@Test
	fun `a mix offers only what applies to all`() {
		assertEquals(emptyList<SourceAction>(), sourceActions(listOf(plain, external)))
		assertEquals(listOf(SourceAction.DISABLE), sourceActions(listOf(plain, plain.copy(isPinned = true))))
		assertEquals(listOf(SourceAction.DELETE, SourceAction.UNPIN), sourceActions(listOf(external, external)))
	}

	@Test
	fun `nothing can be disabled while all sources are enabled`() {
		assertEquals(listOf(SourceAction.PIN), sourceActions(List(2) { plain.copy(canRemove = false) }))
	}

	@Test
	fun `nothing selected has no actions`() {
		assertEquals(emptyList<SourceAction>(), sourceActions(emptyList()))
	}

	@Test
	fun `the tip shows while suggestions are off and it was not closed`() {
		assertEquals(ExplorePromo.Tip, explorePromo(isEnabled = false, isTipOpen = true, emptyList()))
		assertNull(explorePromo(isEnabled = false, isTipOpen = false, emptyList()))
		assertNull(explorePromo(isEnabled = true, isTipOpen = true, emptyList()))
	}
}
