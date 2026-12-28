package io.github.sanketdebnath.engawa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModuleFilesTest {

	/** Two such files become one class in the app, which then crashes on the first call into the lost one. */
	@Test
	fun `no file has the same package and name in two modules`() {
		val files = listOf("../app/src/main", "../core/src/commonMain", "../ui/src/commonMain", "../ui/src/androidMain")
			.flatMap { sourceSet ->
				val root = File(sourceSet, "kotlin")
				root.walk().filter { it.extension == "kt" }.map { it.relativeTo(root).path }
			}
		assertTrue(files.isNotEmpty())
		assertEquals(emptySet<String>(), files.groupingBy { it }.eachCount().filterValues { it > 1 }.keys)
	}

	/** The shared ones have a subclass for Hilt. Asking for the shared one compiles, but crashes when it opens. */
	@Test
	fun `screens never ask for a shared view model`() {
		val shared = namesIn("../ui/src/commonMain/kotlin", Regex("""class (\w+ViewModel)\b"""))
		val requested = namesIn(
			"../app/src/main/kotlin",
			Regex("""iewModels<(\w+)>"""),
			Regex(""": (\w+) by (?:activityV|v)iewModels\(\)"""),
		)
		assertTrue(shared.isNotEmpty() && requested.isNotEmpty())
		assertEquals(emptySet<String>(), requested intersect shared)
	}

	private fun namesIn(folder: String, vararg patterns: Regex): Set<String> = File(folder).walk()
		.filter { it.extension == "kt" }
		.map { it.readText() }
		.flatMap { source -> patterns.asSequence().flatMap { it.findAll(source) } }
		.mapTo(HashSet()) { it.groupValues[1] }
}
