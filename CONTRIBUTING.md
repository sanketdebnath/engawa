# Contributing to Engawa

Agree on new features before you write them. Fixes can go straight to a pull request against this repository, never
against Kotatsu.

## How the fork is handled

- `upstream` is the archived [Kotatsu](https://github.com/KotatsuApp/Kotatsu) repository. It receives no more changes, so
  there is nothing to merge from it.
- `main` is Engawa. Start topic branches from it and merge them back into it.
- `devel` is Kotatsu as it was archived, at commit `34f6e5232`, and never changes. Compare against it to see everything
  Engawa changed: `git diff devel main`.
- The code package is `io.github.sanketdebnath.engawa`. Until 25 December 2026 it was Kotatsu's `org.koitharu.kotatsu`.
  One commit renamed it and changed nothing else, so `git log --follow` and `git blame -M` still reach the old history.
  Only `org.koitharu.kotatsu.parsers` stays, because it is the parser library.
- Patches from other Kotatsu forks need the new names before they apply. Parts that no longer fit land in `.rej` files.
  Do not use `git apply -3`, it looks for the old file versions and fails:

  ```sh
  sed -E 's#org/koitharu/kotatsu/#io/github/sanketdebnath/engawa/#g; s#org\.koitharu\.kotatsu\.parsers#PARSERS#g; s#org\.koitharu\.kotatsu#io.github.sanketdebnath.engawa#g; s#PARSERS#org.koitharu.kotatsu.parsers#g' fork.patch | git apply --reject
  ```

- Anything the user or a server sees uses the Engawa name and the `io.github.sanketdebnath.engawa` application ID.
- Keep `LICENSE` and existing copyright notices. When you take code from another fork, check that its license is
  compatible with GPLv3 and name the source in the commit message.

## Code

- Performance matters more than elegance when the two conflict.
- Use the Kotlin official style. `.editorconfig` holds the formatting rules.
- `core` is the code that Android and the planned desktop version share. It is built for both, so it cannot use Android
  classes. Put new logic there when nothing in it needs Android. `app` is the Android app.
- Comments explain why, not what.
- Commit messages say what changed and why.

## Dependencies

All versions live in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

- Prefer stable releases. Add a new library only when a few lines of code cannot do the job.
- Libraries from JitPack are pinned to a tag or commit, never to a branch.
- Source parsers come from [engawa-parsers](https://github.com/sanketdebnath/engawa-parsers), our fork of [kotatsu-parsers-redo](https://github.com/Kotatsu-Redo/kotatsu-parsers-redo). To update them,
  merge the original into the fork, read the changes since the pinned tag, tag the fork and change `parsers` to the new tag. Report broken sources to the original. Its
  feature for downloading parser code at runtime must stay unused.
- Kotlin, KSP, Hilt, Gradle and the Android Gradle plugin depend on each other. Update them together, and check the
  [versions Kotlin supports](https://kotlinlang.org/docs/gradle-configure-project.html#apply-the-plugin). Two exceptions
  are in place: the Android Gradle plugin is 9.5.3 although Kotlin 2.5.0 is only fully tested up to 9.4.1, and
  `app/build.gradle` forces `kotlin-metadata-jvm` because Hilt 2.61 cannot read Kotlin 2.5 classes without it. Remove
  each one when the next release makes it unnecessary.
- `core/build.gradle` raises jsoup above the version the parsers ask for, to fix known vulnerabilities. Drop that
  once the parsers catch up.
- R8 changes only show up in minified builds. After an update, run a nightly build as well as a debug build.

## Tests

```shell
./gradlew :core:jvmTest :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

The second command needs a device or emulator. When you change the database, add a migration and commit the new schema
from `core/schemas`.

## Signing

Release and nightly builds are signed with the key named in `.engawa/keystore.properties` in your home directory:

```properties
storeFile=/absolute/path/to/key.p12
storePassword=
keyAlias=
keyPassword=
```

Without that file the build succeeds but the APK is unsigned. Never commit a key or its password. Installed copies can
only be updated by a build signed with the same key.
