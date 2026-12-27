package io.github.sanketdebnath.engawa.core.parser.external

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** The sources that other installed apps offer. */
fun Context.getExternalSources(): List<ExternalMangaSource> = packageManager.queryIntentContentProviders(
	Intent("app.kotatsu.parser.PROVIDE_MANGA"), 0,
).map { resolveInfo ->
	ExternalMangaSource(
		packageName = resolveInfo.providerInfo.packageName,
		authority = resolveInfo.providerInfo.authority,
	)
}

fun Context.observeExternalSources(): Flow<List<ExternalMangaSource>> = callbackFlow {
	val receiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context?, intent: Intent?) {
			trySendBlocking(intent)
		}
	}
	ContextCompat.registerReceiver(
		this@observeExternalSources,
		receiver,
		IntentFilter().apply {
			addAction(Intent.ACTION_PACKAGE_ADDED)
			addAction(Intent.ACTION_PACKAGE_VERIFIED)
			addAction(Intent.ACTION_PACKAGE_REPLACED)
			addAction(Intent.ACTION_PACKAGE_REMOVED)
			addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
			addDataScheme("package")
		},
		ContextCompat.RECEIVER_EXPORTED,
	)
	awaitClose { unregisterReceiver(receiver) }
}.onStart {
	emit(null)
}.map {
	getExternalSources()
}.distinctUntilChanged()
	.conflate()
