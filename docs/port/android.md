# Android

Building the app, where it looks for the game, its tests, and how it was
tested. For the game files themselves, see the [game page](white-album-2.md).

## Building

Building was only done on macOS (Apple silicon), on 29 November and 14
December 2026; Linux and Windows were not tried. Upstream's own build guide,
in Chinese, is [`docs/build-and-test.md`](../build-and-test.md).

### 1. Get the source

```bash
git clone <this repository> white-album-2
cd white-album-2
```

There are no submodules.

### 2. Install the tools

- **git**.
- **JDK 17**. Upstream's guide asks for JDK 21; JDK 17 is what this fork was
  built with (the project compiles for Java 17). Point `JAVA_HOME` at it.
- **Android SDK** command-line tools, with these packages:

  ```bash
  sdkmanager "platforms;android-35" "build-tools;35.0.0" \
    "ndk;27.0.12077973" "cmake;3.22.1" "platform-tools"
  ```

  Point `ANDROID_HOME` at the SDK (or write `sdk.dir=<path>` in a
  `local.properties` file at the root, which git ignores).
- **Gradle** is not needed: the wrapper (`./gradlew`) downloads Gradle
  8.10.2 on its first run, and Gradle then downloads the Android Gradle
  Plugin, Kotlin and the libraries. The first build needs internet access.

FFmpeg is **not** built during this step: its libraries are kept, already
built, in `app/src/main/cpp/ffmpeg/`. The app's own native code (the video
bridge, `libwa2movie.so`) is compiled by CMake through Gradle.

### 3. Build the APK

```bash
export JAVA_HOME=<path to JDK 17>
export ANDROID_HOME=<path to the Android SDK>
./gradlew :app:assembleDebug
```

Check that Gradle ends with `BUILD SUCCESSFUL` and returns 0. The APK is
`app/build/outputs/apk/debug/app-debug.apk`, for `arm64-v8a` and `x86_64`.
It is signed with your local Android debug key (`~/.android/debug.keystore`,
created by the SDK if missing).

For a signed release build, upstream's configuration reads
`WA2_KEYSTORE_PATH`, `WA2_KEYSTORE_PASSWORD`, `WA2_KEY_ALIAS` and
`WA2_KEY_PASSWORD`, then `./gradlew :app:assembleRelease`; without them the
release build is signed with the debug key. A release build has not been
made for this fork.

Android refuses to install an update signed with a different key than the
installed app; uninstalling first deletes the saves (see
[saves](white-album-2.md#saves)). Keep using the same key.

### 4. Install it

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

or let [`tools/install-on-device.sh`](../../tools/install-on-device.sh) do
it together with the copy of the game files
([getting started](getting-started.md)).

### Rebuilding FFmpeg (optional)

`app/src/main/cpp/build_ffmpeg.sh` downloads FFmpeg 7.0.2 from ffmpeg.org,
checks its SHA-256, and builds the ten libraries for `arm64-v8a` and
`x86_64` with the NDK; it runs on macOS and Linux. Set `ANDROID_NDK_HOME`
to your NDK folder (the script's default is `~/Android/Sdk/ndk/27.0.12077973`).
FFmpeg writes its
configuration, including the install folder, into the libraries; the
`WA2_FFMPEG_CACHE` variable sets the build folder, so choose one whose path
you do not mind publishing. The libraries in this repository were built with
`WA2_FFMPEG_CACHE=/tmp/wa2port-ffmpeg-cache/reproducible-build-00000`.

## Where the app looks for the game

See the [game page](white-album-2.md#where-the-app-looks-for-the-game). The
app needs no storage permission when the game is in its own folder, and it
asks for no network permission at all.

## Tests

The `:core` module is a plain JVM library with its own unit tests; the app
module has unit tests that run on the computer too:

```bash
./gradlew :core:test
./gradlew :app:testDebugUnitTest
```

Tests that read the game are skipped unless they are given a game folder:

```bash
./gradlew :core:test -Dwa2.root=<game folder>
./gradlew :app:testDebugUnitTest -Dwa2.root=<game folder>
```

The game folder is only read. Upstream's tests run on the Japanese files
(`english = false`); `EnglishPatchTest` and `SubtitlesTest` read the
patch's files. On a folder without upstream's Chinese fan translation
(`ck-gal.pak`, `fon.pak`), six `:core` tests of the Chinese text fail: that
is expected.

### Results (14 December 2026)

On a clean clone of this repository, on macOS (Apple silicon) with JDK 17,
following the steps above:

- `./gradlew :app:assembleDebug`: `BUILD SUCCESSFUL`, exit code 0, in about
  25 seconds (Gradle and the libraries were already in the computer's Gradle
  cache, so the first-time downloads were not exercised). The APK holds the
  `arm64-v8a` and `x86_64` libraries.
- Without a game folder: `:core:test` and `:app:testDebugUnitTest` pass.
- With a game folder (a Windows install of the game with the Todokanai patch
  1.0.3.0 applied, without the Chinese files):
  - `:core:test`: 240 tests, 6 failed, 1 skipped. The six failures are the
    tests that read the Chinese text (`ScenarioTest`, `ArchiveTest`,
    `ImageTest`, `VmTest`, `DeckLayoutTest`,
    `Wa2KotoriQaVerificationTest`); the skipped one needs a generated AI pack
    (`AiPackCorpusTest`).
  - `EnglishPatchTest`: 7 of 7 passed. It finds the four directories of
    `en.pak`, pairs the patch's 218 scenes with their texts (85% of the
    glyphs are ASCII), decodes the 32-bit glyph atlas, and runs 4,000 lines
    of the opening scenes in English with no unknown script operation and no
    missing file.
  - `SubtitlesTest`: 4 of 4 passed, including the pass over the real
    subtitle file.
  - `:app:testDebugUnitTest`: 141 tests, none failed or skipped.

## Testing

- **Emulator**: an Android 14 arm64 emulator was used to work out how to copy the
  game into the app's folder (pushing with `adb`, then `chmod`), on 12
  November 2026.
- **Phone**: a foldable Android phone (Android 17, arm64, 2448×1848 inner
  display). The app was installed and the game copied on 12 November 2026;
  the title screen, the opening movie and the first scene in English were
  checked on the inner display.

What each change was checked with is in its **Checked** line in
[changes](changes.md).
