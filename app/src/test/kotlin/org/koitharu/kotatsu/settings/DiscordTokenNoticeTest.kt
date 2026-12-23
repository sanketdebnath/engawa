package org.koitharu.kotatsu.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.settings.discord.TokenState
import org.koitharu.kotatsu.settings.discord.discordTokenNotice

class DiscordTokenNoticeTest {

	@Test
	fun warnsOnlyWhenTheTokenNeedsAttention() {
		val warned = TokenState.entries.filter { discordTokenNotice(it).isWarning }
		assertEquals(listOf(TokenState.REQUIRED, TokenState.INVALID), warned)
	}
}
