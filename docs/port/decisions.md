# Decisions

The choices made during the port, one per entry: context, options that were
considered, the choice, why, and what follows from it. Where the record does
not say which alternatives were weighed, or why, the entry says so rather
than inventing them.

## Base: a fork of wa2port

- **Context**: playing WHITE ALBUM 2 in English on an Android phone.
- **Options**: [wa2port](https://github.com/codescv/wa2port) (open source,
  MIT, already running the Japanese PC files on Android); a ready-made
  third-party APK of the game for Android; writing an engine from scratch.
- **Choice**: fork wa2port. This was the author's choice.
- **Why**: the notes record the choice, not a detailed comparison. wa2port
  being open source under the MIT licence is what makes changing it and
  publishing the changes possible.
- **Consequences**: the port follows upstream's structure and keeps its code,
  including the features it turns off (below).

## English from the player's patched files, read as they are

- **Context**: the English text, images, font and subtitles of the game come
  from the Todokanai fan patch, which the player applies to the PC game.
- **Options**: not recorded beyond what was done.
- **Choice**: the app reads the patch's own files (`en.pak`,
  `todokanai/subtitles`) at run time, in the order the patch's executable
  uses; nothing is converted or extracted beforehand.
- **Why**: the player copies one folder, the same one the PC game runs from,
  and this repository never needs to contain anything from the patch.
- **Consequences**: without `en.pak` the game runs in Japanese. The code
  depends on the layout of the patch version that was tested (1.0.3.0);
  other versions have not been tried.

## Turn the network features off, keep their code

- **Context**: upstream offers an AI tutor for learning Japanese (online
  models or a downloadable offline pack), a self-update from upstream's
  GitHub releases, and a Chinese/Japanese/side-by-side display switch.
- **Options**: delete those features, or hide them.
- **Choice**: hide them behind three build-time switches in
  [`Features.kt`](../../app/src/main/java/com/wa2port/android/Features.kt),
  all off, and remove the `INTERNET` and `REQUEST_INSTALL_PACKAGES`
  permissions from the manifest.
- **Why**: the aim recorded is an English app that works offline. (The
  self-update would also install upstream's APK, which does not read the
  English patch.) Why the code was hidden rather than deleted is not
  recorded.
- **Consequences**: the app never goes online. Turning a switch back on would
  also need the permissions back in the manifest.

## Subtitles drawn by the app

- **Context**: on PC the patch draws its subtitles with a `d3d9.dll` placed
  next to the game, which cannot exist on Android.
- **Choice**: read `todokanai/subtitles` and draw it in the app, timed by the
  same triggers (sound effect or voice, end line).
- **Why**: not recorded beyond the lack of any other way on Android.
- **Consequences**: the subtitles are drawn as plain text with Android's
  default font, white on a dark band, centred near the top of the picture
  (the code's comment says the PC patch also draws them white, centred, near
  the top); how close this looks to the PC rendering has not been compared.

## The game files go in the app's own folder

- **Context**: the game is about 8 GB; it has to reach the phone.
- **Options**: upstream's folder picker (*Import folder…*, which copies
  through Android's storage access framework), or pushing the files over USB
  with `adb`.
- **Choice**: `adb push` into the app's folder
  (`/sdcard/Android/data/com.wa2port.android/files/wa2/`), followed by
  `chmod -R a+rwX`, wrapped in
  [`tools/install-on-device.sh`](../../tools/install-on-device.sh).
- **Why**: files pushed by `adb` belong to the `shell` user and the app
  cannot read them otherwise (seen on the emulator and on the phone); this
  path needs no storage permission.
- **Consequences**: USB debugging is needed for this route. The in-app
  import was not tried with the patched files.

## Same application id as upstream

- **Context**: the app keeps upstream's id, `com.wa2port.android`.
- **Options**: keep it, or give the fork its own id.
- **Choice**: kept so far; changing it was raised and left open.
- **Why**: with a new id, Android treats the app as a different one: the
  installed copy's 7.9 GB of game data would have to be copied again and its
  saves moved.
- **Consequences**: this app and upstream's cannot be installed side by
  side, and Android refuses to install one over the other when they are
  signed with different keys.

## FFmpeg libraries kept in the repository, rebuilt in a neutral folder

- **Context**: upstream keeps its FFmpeg build (ten `.so` files, LGPL) in
  the repository, with the script that builds them; this fork had to rebuild
  them with the WMA Pro decoder.
- **Choice**: keep the libraries in the repository, as upstream does, and
  rebuild them for publication in a neutral folder.
- **Why**: FFmpeg writes its configuration, including its install folder,
  into the libraries; a build in a personal folder would publish that path.
- **Consequences**: building the app does not need FFmpeg's toolchain. The
  configuration string in the libraries still names the neutral build folder
  under `/tmp` and the Android SDK folder of a Homebrew install on macOS. The
  rebuilt files have not been run on a device (see
  [changes](changes.md#ffmpeg-with-the-wma-pro-decoder)).

## Launcher icon kept from upstream

- **Context**: the launcher icon is upstream's, a blue snowflake, added in
  upstream commit `678d8fb` ("WA2 launcher icon"). Compared with the icon
  resources of the game's executable (`WA2.exe`) when this repository was
  prepared, it is the same picture, resized.
- **Choice**: unchanged; this fork adds no image.
- **Why**: it is what upstream ships, and the app is recognisable by it.
- **Consequences**: the icon is the one piece of the game's own artwork in
  this repository, in the tree and in upstream's history. It belongs to
  Leaf / AQUAPLUS and would be replaced if they asked (see
  [Requests and feedback](../../README.md#requests-and-feedback)).

## Upstream README not reproduced

- **Context**: upstream's README describes the upstream app, including the
  features this fork turns off, and carries a status badge of upstream's
  repository.
- **Choice** (made when preparing this repository for publication): this
  repository's README is the fork's own; it points to upstream and to the
  engine documentation kept in `docs/` instead of reproducing upstream's
  README.
- **Why**: a reader should not take upstream's features, releases or
  badges for this fork's.

## No APK, source only

- **Context**: publishing the fork.
- **Choice** (made when preparing this repository for publication): source
  only; no APK is provided, and none is sent on request.
- **Why**: an APK would be ready to play with a copy of the game, and its
  signing key and contents would need checks that have not been made.
- **Consequences**: players build the app themselves
  ([getting started](getting-started.md)).
