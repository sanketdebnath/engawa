package org.koitharu.kotatsu.settings.sources.catalog

import androidx.compose.runtime.Immutable
import org.koitharu.kotatsu.parsers.model.ContentType

/** @param locale null for every language, empty for sources that cover many */
@Immutable
data class SourcesCatalogFilter(
	val types: Set<ContentType>,
	val locale: String?,
	val isNewOnly: Boolean,
	val isBrokenShown: Boolean,
)

/** @param canChange false when a setting keeps every source added */
@Immutable
data class CatalogState(
	val sections: List<CatalogSection>,
	val workingCount: Int,
	val brokenCount: Int,
	val canChange: Boolean,
)

@Immutable
data class CatalogLanguage(
	val locale: String?,
	val count: Int,
)
