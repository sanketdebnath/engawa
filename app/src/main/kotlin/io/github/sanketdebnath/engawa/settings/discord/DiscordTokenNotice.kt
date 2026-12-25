package io.github.sanketdebnath.engawa.settings.discord

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R

/** What to say under the token. The token itself is a secret and is never part of it. */
internal class DiscordTokenNotice(
	@StringRes val textId: Int,
	val isWarning: Boolean,
)

internal fun discordTokenNotice(state: TokenState) = when (state) {
	TokenState.EMPTY -> DiscordTokenNotice(R.string.discord_not_connected, isWarning = false)
	TokenState.REQUIRED -> DiscordTokenNotice(R.string.discord_not_connected, isWarning = true)
	TokenState.INVALID -> DiscordTokenNotice(R.string.invalid_token, isWarning = true)
	TokenState.VALID -> DiscordTokenNotice(R.string.discord_token_saved, isWarning = false)
	TokenState.CHECKING -> DiscordTokenNotice(R.string.loading_, isWarning = false)
}
