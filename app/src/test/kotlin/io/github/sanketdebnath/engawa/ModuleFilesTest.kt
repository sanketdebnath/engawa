package io.github.sanketdebnath.engawa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModuleFilesTest {

	/** Two such files become one class in the app, which then crashes on the first call into the lost one. */
	@Test
	fun `no file has the same package and name in two modules`() {
		val files = listOf("../app/src/main", "../core/src/commonMain","../ui/src/commonMain", "../ui/src/androidMain")
			.flatMap { sourceSet ->
				val root = File(sourceSet, "kotlin")
				root.walk().filter { it.extension == "kt" }.map { it.relativeTo(root).path }
			}
		assertTrue(files.isNotEmpty())
		assertEquals(emptySet<String>(), files.groupingBy { it }.eachCount().filterValues { it > 1 }.keys)
	}
}
