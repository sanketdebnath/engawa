package io.github.sanketdebnath.engawa.core.util.ext

private val CYRILLIC = charArrayOf(
	'а', 'б', 'в', 'г', 'д', 'е', 'ж', 'з', 'и', 'й', 'к', 'л', 'м', 'н', 'о', 'п',
	'р', 'с', 'т', 'у', 'ф', 'х', 'ц', 'ч', 'ш', 'щ', 'ъ', 'ы', 'ь', 'э', 'ю', 'я', 'ё', 'ў',
)
private val LATIN = arrayOf(
	"a", "b", "v", "g", "d", "e", "zh", "z", "i", "y", "k", "l", "m", "n", "o", "p",
	"r", "s", "t", "u", "f", "h", "ts", "ch", "sh", "sch", "", "i", "", "e", "ju", "ja", "jo", "w",
)

private fun String.transliterate(): String = buildString(length + 5) {
	for (c in this@transliterate) {
		val p = CYRILLIC.binarySearch(c.lowercaseChar())
		when {
			p !in LATIN.indices -> append(c)
			c.isUpperCase() -> append(LATIN[p].uppercase())
			else -> append(LATIN[p])
		}
	}
}

/** Downloads are found again by this name. */
fun String.toFileNameSafe(): String = transliterate()
	.replace(Regex("[^a-z0-9_\\-]", RegexOption.IGNORE_CASE), " ")
	.replace(Regex("\\s+"), "_")
