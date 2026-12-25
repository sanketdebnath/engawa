package io.github.sanketdebnath.engawa.core.parser.external

import android.content.Context

fun ExternalMangaSource.isAvailable(context: Context): Boolean =
	context.packageManager.resolveContentProvider(authority, 0)?.isEnabled == true

fun ExternalMangaSource.resolveName(context: Context): String = cachedName ?: run {
	val pm = context.packageManager
	pm.resolveContentProvider(authority, 0)?.loadLabel(pm)?.toString()?.also { cachedName = it } ?: authority
}
