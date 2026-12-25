package io.github.sanketdebnath.engawa.stats.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class SumByDayTest {

	private val zone = ZoneId.of("Asia/Kolkata")
	private val today = LocalDate.of(2026, 12, 24)

	@Test
	fun sessionsAreAddedToTheirLocalDay() {
		val sessions = listOf(
			session(LocalDateTime.of(2026, 12, 24, 0, 5), 10),
			session(LocalDateTime.of(2026, 12, 23, 23, 55), 20),
			session(LocalDateTime.of(2026, 12, 23, 8, 0), 5),
			session(LocalDateTime.of(2026, 12, 21, 8, 0), 99),
			session(LocalDateTime.of(2026, 12, 25, 8, 0), 99),
		)
		assertEquals(listOf(0L, 25L, 10L), sessions.sumByDay(today, days = 3, zone))
	}

	private fun session(start: LocalDateTime, duration: Long) =
		StatsEntity(mangaId = 1, startedAt = start.atZone(zone).toInstant().toEpochMilli(), duration = duration, pages = 1)
}
