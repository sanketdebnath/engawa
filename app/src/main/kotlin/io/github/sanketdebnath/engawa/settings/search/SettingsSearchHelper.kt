package io.github.sanketdebnath.engawa.settings.search

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.XmlRes
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import androidx.preference.get
import dagger.Reusable
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.backups.ui.periodical.PeriodicalBackupSettingsFragment
import io.github.sanketdebnath.engawa.core.LocalizedAppContext
import io.github.sanketdebnath.engawa.settings.AppearanceSettingsFragment
import io.github.sanketdebnath.engawa.settings.DownloadsSettingsFragment
import io.github.sanketdebnath.engawa.settings.ProxySettingsFragment
import io.github.sanketdebnath.engawa.settings.ReaderSettingsFragment
import io.github.sanketdebnath.engawa.settings.ServicesSettingsFragment
import io.github.sanketdebnath.engawa.settings.StorageAndNetworkSettingsFragment
import io.github.sanketdebnath.engawa.settings.SuggestionsSettingsFragment
import io.github.sanketdebnath.engawa.settings.about.AboutSettingsFragment
import io.github.sanketdebnath.engawa.settings.appearance.ListsSettingsFragment
import io.github.sanketdebnath.engawa.settings.appearance.PrivacySettingsFragment
import io.github.sanketdebnath.engawa.settings.discord.DiscordSettingsFragment
import io.github.sanketdebnath.engawa.settings.nav.NavConfigFragment
import io.github.sanketdebnath.engawa.settings.reader.ReaderControlsSettingsFragment
import io.github.sanketdebnath.engawa.settings.reader.ReaderMoreSettingsFragment
import io.github.sanketdebnath.engawa.settings.reader.ReaderScreenSettingsFragment
import io.github.sanketdebnath.engawa.settings.sources.SourcesSettingsFragment
import io.github.sanketdebnath.engawa.settings.tracker.TrackerSettingsFragment
import io.github.sanketdebnath.engawa.settings.userdata.BackupsSettingsFragment
import io.github.sanketdebnath.engawa.settings.userdata.storage.DataCleanupSettingsFragment
import javax.inject.Inject

@Reusable
@SuppressLint("RestrictedApi")
class SettingsSearchHelper @Inject constructor(
    @LocalizedAppContext private val context: Context,
) {

    fun inflatePreferences(): List<SettingsItem> {
        val preferenceManager = PreferenceManager(context)
        val result = ArrayList<SettingsItem>()
        preferenceManager.inflateTo(result, R.xml.pref_appearance, emptyList(), AppearanceSettingsFragment::class.java)
        val appearance = listOf(context.getString(R.string.appearance))
        preferenceManager.inflateTo(result, R.xml.pref_appearance_lists, appearance, ListsSettingsFragment::class.java)
        preferenceManager.inflateTo(result, R.xml.pref_appearance_main, appearance, NavConfigFragment::class.java)
        preferenceManager.inflateTo(
            result,
            R.xml.pref_appearance_privacy,
            appearance,
            PrivacySettingsFragment::class.java,
        )
        preferenceManager.inflateTo(result, R.xml.pref_sources, emptyList(), SourcesSettingsFragment::class.java)
        preferenceManager.inflateTo(result, R.xml.pref_reader, emptyList(), ReaderSettingsFragment::class.java)
        val reader = listOf(context.getString(R.string.settings_tile_reader))
        preferenceManager.inflateTo(
            result,
            R.xml.pref_reader_controls,
            reader,
            ReaderControlsSettingsFragment::class.java,
        )
        preferenceManager.inflateTo(
            result,
            R.xml.pref_reader_screen,
            reader,
            ReaderScreenSettingsFragment::class.java,
        )
        preferenceManager.inflateTo(result, R.xml.pref_reader_more, reader, ReaderMoreSettingsFragment::class.java)
        preferenceManager.inflateTo(
            result,
            R.xml.pref_network_storage,
            emptyList(),
            StorageAndNetworkSettingsFragment::class.java,
        )
        preferenceManager.inflateTo(result, R.xml.pref_backups, emptyList(), BackupsSettingsFragment::class.java)
        preferenceManager.inflateTo(
            result,
            R.xml.pref_data_cleanup,
            listOf(context.getString(R.string.storage_and_network)),
            DataCleanupSettingsFragment::class.java,
        )
        preferenceManager.inflateTo(result, R.xml.pref_downloads, emptyList(), DownloadsSettingsFragment::class.java)
        preferenceManager.inflateTo(result, R.xml.pref_tracker, emptyList(), TrackerSettingsFragment::class.java)
        preferenceManager.inflateTo(result, R.xml.pref_services, emptyList(), ServicesSettingsFragment::class.java)
        preferenceManager.inflateTo(result, R.xml.pref_about, emptyList(), AboutSettingsFragment::class.java)
        preferenceManager.inflateTo(
            result,
            R.xml.pref_backup_periodic,
            listOf(context.getString(R.string.settings_tile_backup)),
            PeriodicalBackupSettingsFragment::class.java,
        )
        preferenceManager.inflateTo(
            result,
            R.xml.pref_proxy,
            listOf(context.getString(R.string.storage_and_network)),
            ProxySettingsFragment::class.java,
        )
        preferenceManager.inflateTo(
            result,
            R.xml.pref_suggestions,
            listOf(context.getString(R.string.services)),
            SuggestionsSettingsFragment::class.java,
        )
        preferenceManager.inflateTo(
            result,
            R.xml.pref_discord,
            listOf(context.getString(R.string.services)),
            DiscordSettingsFragment::class.java,
        )
        return result
    }

    private fun PreferenceManager.inflateTo(
        result: MutableList<SettingsItem>,
        @XmlRes resId: Int,
        breadcrumbs: List<String>,
        fragmentClass: Class<out Fragment>
    ) {
        val screen = inflateFromResource(context, resId, null)
        val screenTitle = screen.title?.toString()
        screen.inflateTo(
            result = result,
            breadcrumbs = if (screenTitle.isNullOrEmpty()) breadcrumbs else breadcrumbs + screenTitle,
            fragmentClass = fragmentClass,
        )
    }

    private fun PreferenceScreen.inflateTo(
        result: MutableList<SettingsItem>,
        breadcrumbs: List<String>,
        fragmentClass: Class<out Fragment>
    ): Unit = repeat(preferenceCount) { i ->
        val pref = this[i]
        if (pref is PreferenceScreen) {
            val screenTitle = pref.title?.toString()
            pref.inflateTo(
                result = result,
                breadcrumbs = if (screenTitle.isNullOrEmpty()) breadcrumbs else breadcrumbs + screenTitle,
                fragmentClass = fragmentClass,
            )
        } else {
            result.add(
                SettingsItem(
                    key = pref.key ?: return@repeat,
                    title = pref.title ?: return@repeat,
                    breadcrumbs = breadcrumbs,
                    fragmentClass = fragmentClass,
                ),
            )
        }
    }
}
