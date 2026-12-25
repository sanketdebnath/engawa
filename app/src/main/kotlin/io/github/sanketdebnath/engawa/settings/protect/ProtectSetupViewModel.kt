package io.github.sanketdebnath.engawa.settings.protect

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.security.PasswordHasher
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import org.koitharu.kotatsu.parsers.util.isNumeric
import javax.inject.Inject

@HiltViewModel
class ProtectSetupViewModel @Inject constructor(
	private val settings: AppSettings,
) : BaseViewModel() {

	val onPasswordSet = MutableEventFlow<Unit>()
	val onPasswordMismatch = MutableEventFlow<Unit>()

	val isBiometricEnabled
		get() = settings.isBiometricProtectionEnabled

	fun setPassword(password: String, repeated: String) {
		if (password != repeated) {
			onPasswordMismatch.call(Unit)
			return
		}
		launchLoadingJob(Dispatchers.Default) {
			settings.appPassword = PasswordHasher.hash(password)
			settings.isAppPasswordNumeric = password.isNumeric()
			onPasswordSet.call(Unit)
		}
	}

	fun setBiometricEnabled(isEnabled: Boolean) {
		settings.isBiometricProtectionEnabled = isEnabled
	}
}
