package io.github.sanketdebnath.engawa.stats.domain

enum class StatsPeriod(val days: Int) {

	DAY(1),
	WEEK(7),
	MONTH(30),
	MONTHS_3(90),
	ALL(Int.MAX_VALUE),
}
