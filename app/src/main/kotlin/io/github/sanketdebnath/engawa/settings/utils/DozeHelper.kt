package io.github.sanketdebnath.engawa.settings.utils

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.powerManager

@SuppressLint("BatteryLife")
class DozeHelper(
	private val fragment: Fragment,
) {

	/** Whether there is still something to turn off. Call [update] before reading it. */
	var isAvailable by mutableStateOf(false)
		private set

	private val startForDozeResult = fragment.registerForActivityResult(
		ActivityResultContracts.StartActivityForResult(),
	) {
		update()
	}

	fun update() {
		val context = fragment.context ?: return
		val powerManager = context.powerManager ?: return
		isAvailable = !powerManager.isIgnoringBatteryOptimizations(context.packageName)
	}

	fun startIgnoreDoseActivity(): Boolean {
		val context = fragment.context ?: return false
		val packageName = context.packageName
		val powerManager = context.powerManager ?: return false
		return if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
			try {
				val intent = Intent(
					Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
					"package:$packageName".toUri(),
				)
				startForDozeResult.launch(intent)
				true
			} catch (e: ActivityNotFoundException) {
				Snackbar.make(fragment.requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
				false
			}
		} else {
			false
		}
	}
}
