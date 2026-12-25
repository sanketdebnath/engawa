package io.github.sanketdebnath.engawa.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.settings.userdata.backupFrequencyIndex

class BackupFrequencyIndexTest {

	private val values = arrayOf("0.25", "1", "2", "7", "14", "30")

	@Test
	fun findsWholeNumbersAndFractions() {
		assertEquals(0, backupFrequencyIndex(values, 0.25f))
		assertEquals(3, backupFrequencyIndex(values, 7f))
		assertEquals(-1, backupFrequencyIndex(values, 0f))
	}
}
