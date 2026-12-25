package io.github.sanketdebnath.engawa.scrobbling.common.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R

enum class ScrobblerService(
	val id: Int,
	@StringRes val titleResId: Int,
	@DrawableRes val iconResId: Int,
) {

	// Compose cannot load ic_shikimori, which only adds a tint to this picture
	SHIKIMORI(1, R.string.shikimori, R.drawable.ic_shikimori_raw),
	ANILIST(2, R.string.anilist, R.drawable.ic_anilist),
	MAL(3, R.string.mal, R.drawable.ic_mal),
	KITSU(4, R.string.kitsu, R.drawable.ic_kitsu)
}
