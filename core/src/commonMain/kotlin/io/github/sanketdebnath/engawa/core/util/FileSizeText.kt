package io.github.sanketdebnath.engawa.core.util

import java.text.DecimalFormat
import kotlin.math.log10
import kotlin.math.pow

/** @param units names of the units from bytes upwards, separated by "|" */
fun fileSizeText(bytes: Long, units: String): String {
	val names = units.split('|')
	if (bytes <= 0) {
		return "0 ${names.first()}"
	}
	val step = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceAtMost(names.lastIndex)
	return DecimalFormat("#,##0.#").format(bytes / 1024.0.pow(step)) + " " + names[step]
}
