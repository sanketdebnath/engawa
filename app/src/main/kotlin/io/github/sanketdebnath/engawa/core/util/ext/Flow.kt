package io.github.sanketdebnath.engawa.core.util.ext

import android.os.SystemClock
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.flow.update
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.parsers.util.suspendlazy.SuspendLazy
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

fun <T> Flow<T>.onEachIndexed(action: suspend (index: Int, T) -> Unit): Flow<T> {
	val counter = AtomicInteger(0)
	return transform { value ->
		action(counter.getAndIncrement(), value)
		return@transform emit(value)
	}
}

fun <T> Flow<T>.throttle(timeoutMillis: Long): Flow<T> = throttle { timeoutMillis }

fun <T> Flow<T>.throttle(timeoutMillis: (T) -> Long): Flow<T> {
	var lastEmittedAt = 0L
	return transformLatest { value ->
		val delay = timeoutMillis(value)
		val now = SystemClock.elapsedRealtime()
		if (delay > 0L) {
			if (lastEmittedAt + delay < now) {
				delay(lastEmittedAt + delay - now)
			}
		}
		emit(value)
		lastEmittedAt = now
	}
}

fun <T> Flow<T>.zipWithPrevious(): Flow<Pair<T?, T>> = flow {
	var previous: T? = null
	collect { value ->
		val result = previous to value
		previous = value
		emit(result)
	}
}

fun tickerFlow(interval: Long, timeUnit: TimeUnit): Flow<Long> = flow {
	while (true) {
		emit(SystemClock.elapsedRealtime())
		delay(timeUnit.toMillis(interval))
	}
}

fun <T> Flow<T>.withTicker(interval: Long, timeUnit: TimeUnit) = channelFlow<T> {
	onCompletion { cause ->
		close(cause)
	}.combine(tickerFlow(interval, timeUnit)) { x, _ -> x }
		.transformWhile<T, Unit> { trySend(it).isSuccess }
		.collect()
}

fun <T> SuspendLazy<T>.asFlow() = flow { emit(runCatchingCancellable { get() }) }

suspend fun <T> SendChannel<T>.sendNotNull(item: T?) {
	if (item != null) {
		send(item)
	}
}

fun <T> MutableStateFlow<List<T>>.append(item: T) {
	update { list -> list + item }
}

fun <T> Flow<T>.concat(other: Flow<T>) = flow {
	emitAll(this@concat)
	emitAll(other)
}
