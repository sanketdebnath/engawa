package io.github.sanketdebnath.engawa.list.domain

import io.github.sanketdebnath.engawa.core.db.entity.toEntity
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag

sealed interface ListFilterOption {

	val groupKey: String

	data object Downloaded : ListFilterOption {

		override val groupKey: String
			get() = "_downloaded"
	}

	enum class Macro : ListFilterOption {

		COMPLETED,
		NEW_CHAPTERS,
		FAVORITE,
		NSFW,
		;

		override val groupKey: String
			get() = name
	}

	data class Branch(
		val name: String?,
		val chaptersCount: Int,
	) : ListFilterOption {

		override val groupKey: String
			get() = "_branch"
	}

	data class Tag(
		val tag: MangaTag
	) : ListFilterOption {

		val tagId: Long = tag.toEntity().id

		override val groupKey: String
			get() = "_tag"
	}

	data class Favorite(
		val categoryId: Long,
		val title: String,
	) : ListFilterOption {

		override val groupKey: String
			get() = "_favcat"
	}

	data class Source(
		val mangaSource: MangaSource
	) : ListFilterOption {

		override val groupKey: String
			get() = "_source"
	}

	data class Inverted(
		val option: ListFilterOption,
	) : ListFilterOption {

		override val groupKey: String
			get() = "_inv" + option.groupKey
	}

	companion object {

		val SFW = Inverted(Macro.NSFW)

		val NOT_FAVORITE = Inverted(Macro.FAVORITE)
	}
}
