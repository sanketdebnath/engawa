package org.koitharu.kotatsu.library.ui

import android.os.Bundle
import android.view.View
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.BaseActivity
import org.koitharu.kotatsu.databinding.ActivitySectionBinding

/** Shows one section on its own, opened from another screen, a widget or a notification. */
@AndroidEntryPoint
abstract class SectionActivity(private val fragmentClass: Class<out Fragment>) :
	BaseActivity<ActivitySectionBinding>() {

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(ActivitySectionBinding.inflate(layoutInflater))
		if (supportFragmentManager.findFragmentById(R.id.container) == null) {
			supportFragmentManager.commit {
				setReorderingAllowed(true)
				replace(R.id.container, fragmentClass, intent.extras)
			}
		}
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat = insets
}
