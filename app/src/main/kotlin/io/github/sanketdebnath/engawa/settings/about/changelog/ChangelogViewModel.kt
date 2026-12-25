package io.github.sanketdebnath.engawa.settings.about.changelog

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.jsoup.internal.StringUtil
import io.github.sanketdebnath.engawa.core.github.AppUpdateRepository
import io.github.sanketdebnath.engawa.core.github.AppVersion
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class ChangelogViewModel @Inject constructor(
	private val appUpdateRepository: AppUpdateRepository,
) : BaseViewModel() {

	val changelog = MutableStateFlow<String?>(null)
	val latest = MutableStateFlow<AppVersion?>(null)

	init {
		launchLoadingJob(Dispatchers.Default) {
			val versions = appUpdateRepository.getAvailableVersions()
			latest.value = versions.maxByOrNull { it.versionId }
			val stringJoiner = StringUtil.StringJoiner("\n\n\n")
			for (version in versions) {
				stringJoiner.add("# ")
					.append(version.name)
					.append("\n\n")
					.append(version.description)
			}
			changelog.value = stringJoiner.complete()
		}
	}
}
