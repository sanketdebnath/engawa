package io.github.sanketdebnath.engawa.list.ui.config

import java.io.Serializable

/** Can be stored, because Android hands it to a sheet that may have to be built again. */
sealed interface ListConfigSection : Serializable {

	data object History : ListConfigSection

	data object General : ListConfigSection

	data class Favorites(
		val categoryId: Long,
	) : ListConfigSection

	data object Suggestions : ListConfigSection

	data object Updated : ListConfigSection
}
