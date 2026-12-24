package org.koitharu.kotatsu.settings.protect

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.security.PasswordHasher
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.util.ext.MutableEventFlow
import org.koitharu.kotatsu.core.util.ext.call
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
