package io.github.sanketdebnath.engawa.core.ui.model

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.core.ui.compose.dateText
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.days_ago
import io.github.sanketdebnath.engawa.ui.resources.just_now
import io.github.sanketdebnath.engawa.ui.resources.months_ago
import io.github.sanketdebnath.engawa.ui.resources.this_month
import io.github.sanketdebnath.engawa.ui.resources.today
import io.github.sanketdebnath.engawa.ui.resources.unknown
import io.github.sanketdebnath.engawa.ui.resources.yesterday
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.time.LocalDate

sealed interface DateTimeAgo {

	@Composable
	fun text(): String

	data object JustNow : DateTimeAgo {

		@Composable
		override fun text() = stringResource(Res.string.just_now)
	}

	data object Today : DateTimeAgo {

		@Composable
		override fun text() = stringResource(Res.string.today)
	}

	data object Yesterday : DateTimeAgo {

		@Composable
		override fun text() = stringResource(Res.string.yesterday)
	}

	data class DaysAgo(val days: Int) : DateTimeAgo {

		@Composable
		override fun text() = pluralStringResource(Res.plurals.days_ago, days, days)
	}

	data class MonthsAgo(val months: Int) : DateTimeAgo {

		@Composable
		override fun text() = if (months == 0) {
			stringResource(Res.string.this_month)
		} else {
			pluralStringResource(Res.plurals.months_ago, months, months)
		}
	}

	data class Absolute(private val date: LocalDate) : DateTimeAgo {

		@Composable
		override fun text() = if (date.toEpochDay() == 0L) stringResource(Res.string.unknown) else dateText(date)
	}
}
