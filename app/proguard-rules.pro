-optimizationpasses 8
-dontobfuscate
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
	public static void checkExpressionValueIsNotNull(...);
	public static void checkNotNullExpressionValue(...);
	public static void checkReturnedValueIsNotNull(...);
	public static void checkFieldIsNotNull(...);
	public static void checkParameterIsNotNull(...);
	public static void checkNotNullParameter(...);
}

-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn coil3.PlatformContext

-keep class io.github.sanketdebnath.engawa.settings.NotificationSettingsLegacyFragment { <init>(); }
-keep class io.github.sanketdebnath.engawa.settings.about.changelog.ChangelogFragment { <init>(); }

-keep class io.github.sanketdebnath.engawa.core.exceptions.* { *; }
-keep class io.github.sanketdebnath.engawa.core.prefs.ScreenshotsPolicy { *; }
-keep class io.github.sanketdebnath.engawa.backups.ui.periodical.PeriodicalBackupSettingsFragment { *; }
-keep class org.jsoup.parser.Tag
-keep class org.jsoup.internal.StringUtil
