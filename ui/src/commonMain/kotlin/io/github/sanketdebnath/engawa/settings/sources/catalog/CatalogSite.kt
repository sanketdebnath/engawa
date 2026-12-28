package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.catalogue_section_broken
import io.github.sanketdebnath.engawa.ui.resources.catalogue_section_many
import io.github.sanketdebnath.engawa.ui.resources.catalogue_section_single
import io.github.sanketdebnath.engawa.ui.resources.catalogue_section_versions
import org.jetbrains.compose.resources.StringResource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.util.Locale

private const val MIN_LANGUAGE_LENGTH = 4

/** Two sources with the same id are one website in different languages. */
data class SiteId(val name: String, val title: String)

@Immutable
data class CatalogSource(
	val source: ParserMangaSource,
	val isAdded: Boolean,
)

@Immutable
data class CatalogSite(
	val id: SiteId,
	val versions: List<CatalogSource>,
) {

	/** One entry of the library can cover many languages, and then it names none. */
	val hasManyLanguages: Boolean
		get() = versions.any { it.source.locale.isEmpty() }

	fun versionFor(locale: String?): CatalogSource =
		versions.find { it.source.locale == locale }
			?: versions.find { it.source.locale.isEmpty() }
			?: versions.first()
}

enum class CatalogSectionKind(val title: StringResource) {
	MANY_LANGUAGES(Res.string.catalogue_section_many),
	SEVERAL_VERSIONS(Res.string.catalogue_section_versions),
	SINGLE(Res.string.catalogue_section_single),
	BROKEN(Res.string.catalogue_section_broken),
}

@Immutable
data class CatalogSection(
	val kind: CatalogSectionKind,
	val sites: List<CatalogSite>,
)

/** Sites that can be read in [locale], or all of them when it is null. */
fun List<CatalogSource>.toSites(locale: String?): List<CatalogSite> =
	groupBy { siteOf(it.source.name, it.source.title, it.source.locale) }
		.map { (id, versions) -> CatalogSite(id, versions.sortedBy { it.source.locale }) }
		.filter { site ->
			locale == null || site.hasManyLanguages || site.versions.any { it.source.locale == locale }
		}
		.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.id.title })

/**
 * Finds the site behind a source. The library names language versions like `MANGAFIRE_PTBR` and
 * "MangaFire Portuguese (Brazil)". Only when both the name and the title end in the source's own language is
 * that ending dropped. Everything else, such as mirrors on another domain, stays a site of its own.
 */
fun siteOf(name: String, title: String, locale: String): SiteId {
	val ownId = SiteId(name, title)
	if (locale.isEmpty()) {
		return ownId
	}
	val suffix = "_" + locale.uppercase(Locale.ROOT)
	val suffixStart = name.lastIndexOf(suffix)
	if (suffixStart <= 0 || !isRegion(name.substring(suffixStart + suffix.length))) {
		return ownId
	}
	val siteTitle = title.withoutLanguage(locale)
	return if (siteTitle.isEmpty() || siteTitle == title) {
		ownId
	} else {
		SiteId(name.substring(0, suffixStart), siteTitle)
	}
}

/** What may follow the language in a name: nothing, `BR`, `_BR`, `LA` or `_419`. */
private fun isRegion(text: String): Boolean {
	val region = text.removePrefix("_")
	return text.isEmpty() || (region.length in 2..3 && region.all { it.isLetterOrDigit() })
}

private fun String.withoutLanguage(locale: String): String {
	val bare = if (endsWith(')')) substringBeforeLast('(').trimEnd() else this
	val lastWord = bare.substringAfterLast(' ', "")
	val language = Locale.forLanguageTag(locale)
	// The first letters are enough, because the library also writes "Indonesia" for Indonesian
	val isLanguage = lastWord.length >= MIN_LANGUAGE_LENGTH &&
		listOf(language.getDisplayLanguage(Locale.ENGLISH), language.getDisplayLanguage(language))
			.any { it.startsWith(lastWord, ignoreCase = true) }
	return if (isLanguage) bare.substringBeforeLast(' ').trimEnd() else bare
}
