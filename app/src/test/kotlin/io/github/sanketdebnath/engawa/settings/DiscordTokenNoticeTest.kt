package io.github.sanketdebnath.engawa.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.settings.discord.TokenState
import io.github.sanketdebnath.engawa.settings.discord.discordTokenNotice

class DiscordTokenNoticeTest {

	@Test
	fun warnsOnlyWhenTheTokenNeedsAttention() {
		val warned = TokenState.entries.filter { discordTokenNotice(it).isWarning }
		assertEquals(listOf(TokenState.REQUIRED, TokenState.INVALID), warned)
	}
}
