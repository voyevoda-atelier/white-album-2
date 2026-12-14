# WHITE ALBUM 2 on phones

Play the PC visual novel **WHITE ALBUM 2** (Leaf / AQUAPLUS) in English on a
phone, with the fan translation by **Todokanai TL** and its subtitles, using
**your own copy of the game** with that patch applied. No APK and no game
file is provided, and none will be sent on request.

**Platforms:** Android today (tested on a foldable phone). iOS: not done.

> **Unofficial fan project, not affiliated with or endorsed by Leaf /
> AQUAPLUS or by Todokanai TL.** This repository contains no file of the game
> or of the English patch and links to none: no archive, script, image,
> sound or video. Those, and the English text, come from the copy of the game
> you own and the patch you applied to it. There is one exception: the
> launcher icon, a snowflake, is the icon of the game's own executable, as
> shipped by the upstream project; it belongs to Leaf / AQUAPLUS and will be
> replaced if they ask (see
> [decisions](docs/port/decisions.md#launcher-icon-kept-from-upstream)).
> Upstream's code and tests also quote a few lines of the script and list the
> titles of the scenes and of the music tracks.

WHITE ALBUM 2 is a long visual novel, almost all reading, which suits a
phone; its PC editions run on Windows and are in Japanese. Game page on
VNDB: [v7771](https://vndb.org/v7771).

**Buying the game.** VNDB lists no official English release (checked on 14
December 2026). The game was released in Japanese by Leaf / AQUAPLUS; its
latest PC editions listed on VNDB date from 2018 (*WHITE ALBUM2 EXTENDED
EDITION* and a Windows 10 edition without its bonus disc).
The PC editions are rated 18+. This port has been tested with one PC install that
had the English patch applied; it has not been tried with an install made
from the Extended Edition discs (see the [game page](docs/port/white-album-2.md#edition)).

Under the hood it is a fork of [wa2port](https://github.com/codescv/wa2port),
a reimplementation of the WHITE ALBUM 2 engine in Kotlin and C by Chi Zhang
(codescv), which its author describes as clean-room. wa2port runs the Japanese files and the Chinese fan
translation; this fork makes it read the English patch, translates the app's
interface into English and turns off its network features. The work is
documented in [`docs/port/`](docs/port/README.md).

## Getting started

There is no ready-made APK: you build the app once, then copy your own game
folder to the phone. In short:

1. Apply the Todokanai English patch to your PC install of the game, as the
   patch explains.
2. Build the app: `./gradlew :app:assembleDebug` (JDK 17 and the Android SDK
   with NDK `27.0.12077973`).
3. With USB debugging on, run `tools/install-on-device.sh <game folder>`: it
   installs the app and copies about 8 GB of game files into its folder.
4. Open the app on the phone.

The step-by-step guide, with the exact file list and a troubleshooting
table, is [`docs/port/getting-started.md`](docs/port/getting-started.md).

## Contents

- [Getting started](#getting-started)
- [What you need to provide](#what-you-need-to-provide)
- [Building (Android)](#building-android)
- [What this fork changes](#what-this-fork-changes)
- [Tools](#tools)
- [Known limitations](#known-limitations)
- [Requests and feedback](#requests-and-feedback)
- [Credits and licences](#credits-and-licences)
- [Upstream documentation](#upstream-documentation)

## What you need to provide

Your own, legally obtained PC copy of WHITE ALBUM 2, with the Todokanai
English patch applied to it (tested with version 1.0.3.0 of the patch). The
folder must hold `script.pak`, `en.pak` (from the patch), the other `.pak`
archives (`bak`, `char`, `fnt`, `grp`, `BGM.PAK`, `SE.PAK`, `VOICE.PAK`,
`mv*.pak`), the `IC/` folder and `todokanai/subtitles` (from the patch).

**Android:** the app reads the game from its own folder,
`/sdcard/Android/data/com.wa2port.android/files/wa2/` (about 7.9 GB on the
phone tested). No permission is needed. After an `adb push` into that
folder, make the files readable by the app (`chmod -R a+rwX`); the install
script does this for you. Without `en.pak` the game runs in Japanese.

Saves are kept in the app's private storage and are lost if the app is
uninstalled. Details (files, saves, subtitles, known issues):
[`docs/port/white-album-2.md`](docs/port/white-album-2.md).

## Building (Android)

Building was only done on macOS (Apple silicon); Linux and Windows were not
tried. You need: JDK 17, the Android SDK with platform 35, NDK
`27.0.12077973` and CMake `3.22.1`. Gradle 8.10.2 is downloaded by the
wrapper. The FFmpeg libraries are already built and kept in the repository,
so FFmpeg is not rebuilt unless you want to. The exact steps are in
[`docs/port/android.md`](docs/port/android.md#building); in short:

```bash
git clone <this repository> && cd <its folder>
export JAVA_HOME=<path to JDK 17>
export ANDROID_HOME=<path to the Android SDK>
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## What this fork changes

Five code commits on top of upstream `48ea134` (v1.4.15), one chapter each
in [`docs/port/changes.md`](docs/port/changes.md), then the install tool and
the documentation.

- **FFmpeg with WMA Pro**: the patch's subtitled videos have WMA Pro audio;
  the `wmapro` decoder is added and `build_ffmpeg.sh` also runs on macOS.
- **The English patch (`en.pak`)**: the patch's archive is searched before
  the stock archives, as the patch's own `WA2_en.exe` does; scenes the patch
  re-split are paired again; `~` read as a comma; 32-bit glyph atlas with a
  built-in shadow.
- **English interface, offline app**: menus, settings, galleries, saves and
  messages in English; upstream's network features (AI help for learning
  Japanese, self-update) and the Chinese/Japanese switch are turned off by
  the switches of
  [`Features.kt`](app/src/main/java/com/wa2port/android/Features.kt) (the
  code is kept); the manifest no longer asks for `INTERNET` or
  `REQUEST_INSTALL_PACKAGES`.
- **Todokanai subtitles**: `todokanai/subtitles` (passages with sound but no
  text: roll calls, radio, songs) is read and drawn at the top of the
  picture, timed as on PC; the voices of those passages are now played
  (upstream skipped them).
- **Neutral text preview**: the preview in the text settings shows a neutral
  name and sentence instead of a line in the style of the game's script.

## Tools

[`tools/install-on-device.sh`](tools/install-on-device.sh) (bash, adb):
installs the APK, starts the app once so that it creates its folder, copies
the game files that are missing, makes them readable for the app and checks
their sizes. It contains no game data and changes nothing in your game
folder.

## Known limitations

- The libraries in `app/src/main/cpp/ffmpeg/` were rebuilt in a neutral
  folder for this repository; the build that was tried on the phone used
  libraries built from the same script and options, but these exact files
  have not been run on a device.
- Playing one of the patch's subtitled videos (WMA Pro audio), the drawing
  of the Todokanai subtitles on screen and the in-app *Import folder…* screen
  with the patched files are not recorded as checked on a device.
- Content added by the Extended Edition has not been tried, and whether the
  tested version of the patch translates it was not checked.
- `tools/install-on-device.sh` was rewritten for this repository from a
  script that was used on the phone; this version has not been run against a
  device.
- The application id is upstream's, `com.wa2port.android`: this app and
  upstream's cannot be installed side by side.
- Only the `arm64-v8a` ABI has been tried on a device.

## Requests and feedback

This is a hobby project, done in spare time, with no promise of support.

- **Something does not work**: open an issue and say which edition of the
  game you have, the version of the English patch, your phone and Android
  version, and what you see.
- **Another platform** (iOS, or a desktop build): open an issue. The engine's
  core is plain Kotlin on the JVM, and other targets can be looked at if
  there is interest.
- **Another visual novel** you would like to play on a phone: requests are
  welcome as issues too. Whether it is feasible depends on the game's
  engine.
- **Rights holders**: to have something removed from this repository, open
  an issue saying what and why; it will be handled promptly.

Please do not post game files, patch files, download links or keys in
issues. This project provides no APK and no game file, and will not send any
on request.

## Credits and licences

- Engine: [wa2port](https://github.com/codescv/wa2port), copyright 2026
  wa2port contributors (its history is the work of Chi Zhang),
  [MIT licence](LICENSE). The reverse
  engineering, the engine, the app and the documentation in `docs/` (outside
  `docs/port/`) come from that project. This fork starts from upstream commit
  `48ea134` (v1.4.15); its changes, the tool and `docs/port/` are under the
  same MIT licence.
- [FFmpeg](https://ffmpeg.org/) 7.0.2, minimal build without GPL or non-free
  parts, LGPL v2.1 or later, dynamically linked; built by
  `app/src/main/cpp/build_ffmpeg.sh` from the official source archive, whose
  SHA-256 the script checks (see
  [`app/src/main/cpp/ffmpeg/COPYING.LGPLv2.1`](app/src/main/cpp/ffmpeg/COPYING.LGPLv2.1)
  and [`app/src/main/cpp/ffmpeg/README.md`](app/src/main/cpp/ffmpeg/README.md)).
- Gradle wrapper (`gradle/wrapper/gradle-wrapper.jar`, `gradlew`): Gradle,
  Apache License 2.0, as shipped by upstream.
- English translation: the WHITE ALBUM 2 patch by **Todokanai TL**; all the
  English text, the edited images, the font and the subtitles are their
  work. This repository contains none of it, only code that reads the files
  of the patch you applied.
- WHITE ALBUM 2 is a work of Leaf / AQUAPLUS. WHITE ALBUM 2 and its logo are
  trademarks of their owners; they are named here only to identify the game
  this port runs. The PC editions are for adults; this repository contains
  no adult content, and nothing of the game apart from the launcher icon
  and the quotations named at the top of this page.
- This is a personal hobby project. Its author chose what to port, provided
  the game and made the decisions recorded in
  [`docs/port/decisions.md`](docs/port/decisions.md); the checks on a device
  listed in these pages were made on the author's phone (the copy of the
  game data was first worked out on an emulator). An AI assistant did much of
  the investigation and wrote most of the changes, the tool and the
  documentation, under the author's direction.

## Upstream documentation

This repository is a fork and keeps upstream's files. For the engine itself
(how the game's formats were worked out, the architecture, the tests), see
[wa2port](https://github.com/codescv/wa2port) and the pages kept in this
tree: [`docs/architecture.md`](docs/architecture.md),
[`docs/reverse-engineering.md`](docs/reverse-engineering.md),
[`docs/WA2_LSCR_Spec.md`](docs/WA2_LSCR_Spec.md) and
[`docs/build-and-test.md`](docs/build-and-test.md). They describe the
upstream app, with its Chinese/Japanese bilingual display, its AI help for
learning Japanese and its self-update; in this fork those three features
are turned off (see [What this fork changes](#what-this-fork-changes)).
Upstream's own README is not reproduced here.
