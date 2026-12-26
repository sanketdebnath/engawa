# Engawa

Engawa is a free and open-source manga reader for Android. It is a modified fork of
[Kotatsu](https://github.com/KotatsuApp/Kotatsu), which was shut down and archived in 2025.

Version 1.0.0 is being tested and not published yet. Until then, [build it from source](#building).

## Features

- Browse and search online manga sources, with filters by genre and more
- Favourites in your own categories, reading history, bookmarks and incognito mode
- Download manga to read offline, and open CBZ archives from elsewhere
- Read left to right, right to left, top to bottom, as a webtoon strip, or two pages side by side
- A feed of new chapters, with notifications and suggestions
- Tracking through Shikimori, AniList, MyAnimeList and Kitsu
- App lock with a password or fingerprint

Engawa needs Android 7.0 or newer.

## What changed from Kotatsu

Engawa starts from Kotatsu commit
[`34f6e5232`](https://github.com/KotatsuApp/Kotatsu/commit/34f6e5232), the last one before the archive. It has been modified since December 2026:

- **Identity:** Engawa has its own name, application ID, code package and signing key. It installs next to Kotatsu and cannot update an
  existing Kotatsu installation.
- **Sources:** the archived parser library is replaced by its maintained fork,
  [kotatsu-parsers-redo](https://github.com/Kotatsu-Redo/kotatsu-parsers-redo), taken from our own copy,
  [engawa-parsers](https://github.com/sanketdebnath/engawa-parsers).
- **Design:** every screen is rebuilt in Jetpack Compose, with one ink, paper and vermilion palette in light, dark and
  black. The page engine of the reader is new. The old one can be turned on again in the reader settings.
- **Security:** see [below](#security).
- **Build:** current versions of Kotlin, the Android build tools and the libraries.

The Git history lists every change. How the fork is maintained is described in [CONTRIBUTING.md](CONTRIBUTING.md).

### Still tied to Kotatsu

- Links that start with `kotatsu://` or `https://kotatsu.app` still open in the app, and shared links point to `kotatsu.app`.
- The tracker and Discord integrations still use the client IDs registered for Kotatsu.
- The default sync server is Kotatsu's. It may be offline, so do not rely on sync as a backup.

Everything that Engawa takes from other repositories is listed in
[architecture and discrepancies](docs/architecture-and-discrepancies.md).

## Security

- HTTPS certificates are always checked, and certificates installed by the user are not trusted.
- Sync and tracker clients refuse plain HTTP. Manga sources may still use it, because some sites offer nothing else.
- Tracker tokens are encrypted with a key held in the Android Keystore. The app lock password is stored as a salted hash.
- Backups leave out passwords and tokens. Restoring one does not remove the app lock.
- There is no crash reporter.
- Source parsers are pinned to a fixed commit and built into the app. No code is downloaded at runtime.

Known gaps:

- The Discord token is stored unencrypted on the device.
- The app still requests access to all files, because custom download folders use file paths.

## Building

You need JDK 17 or newer and the Android SDK with platform 37.1.

```shell
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug`. Release and nightly builds are unsigned unless you provide your own
key, as described in [CONTRIBUTING.md](CONTRIBUTING.md#signing).

Official builds are signed with the certificate that has this SHA-256 fingerprint. Check it with
`apksigner verify --print-certs`:

```plaintext
091511276b48d384e37bf5b50bb6b17f0e5ff0307cc6e71984b76161a8b637de
```

## License

Engawa is licensed under the [GNU General Public License v3.0](LICENSE), the same license as Kotatsu. If you distribute
a modified version, you must share its source under the same license and state what you changed.

Copyright for the original work belongs to the Kotatsu contributors. Engawa is maintained separately, and the Kotatsu
developers neither endorse nor support it.

## Content

Engawa hosts and distributes no manga. It displays content from third-party websites, and its developers have no
affiliation with them. Send takedown requests to the website that hosts the content.
