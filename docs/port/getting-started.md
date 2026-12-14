# Getting started

From "I have this repository and my copy of WHITE ALBUM 2" to "the game runs
in English on my phone". It takes one build of the app and one copy of about
8 GB over USB.

This project provides no APK and no game file. You need your own PC copy of
the game and the Todokanai English patch; this guide does not say where to
get them.

## What you need

- **The game**: a Windows install of WHITE ALBUM 2, in Japanese (see the
  [edition notes](white-album-2.md#edition)).
- **The English patch** by Todokanai TL, applied to that install as the patch
  explains (tested with version 1.0.3.0).
- **A computer** to build the app. Only macOS (Apple silicon) has been used;
  Linux and Windows were not tried. The game install itself
  can come from a Windows PC: only its folder is needed.
- **An Android phone** (arm64, Android 8.0 or later) with about 9 GB free, USB debugging turned on
  (*Developer options*), and a USB cable.
- On the computer: JDK 17, the Android SDK (platform 35, NDK 27.0.12077973,
  CMake 3.22.1, platform-tools for `adb`), and internet access for the first
  build. Details: [Android, building](android.md#building).

## 1. Build the app

```bash
git clone <this repository> white-album-2
cd white-album-2
export JAVA_HOME=<path to JDK 17>
export ANDROID_HOME=<path to the Android SDK>
./gradlew :app:assembleDebug
```

Gradle must end with `BUILD SUCCESSFUL`. The APK is
`app/build/outputs/apk/debug/app-debug.apk`.

## 2. Check the game folder

On the computer, the folder of your patched install should contain at least:

```text
script.pak  en.pak
bak.pak  char.pak  fnt.pak  grp.pak
BGM.PAK  SE.PAK  VOICE.PAK
mv*.pak
IC/            (with its .pak files)
todokanai/subtitles
```

`en.pak` and `todokanai/` come from the English patch. Without `en.pak` the
game runs in Japanese. The full table is on the
[game page](white-album-2.md#files-to-provide). If the install is on a
Windows PC, copy that folder to the computer you build on.

## 3. Install the app and copy the game

Connect the phone, accept the USB debugging prompt on it, then:

```bash
tools/install-on-device.sh <game folder>
```

The script installs the APK, opens the app once so that it creates its own
folder, copies the game files into
`/sdcard/Android/data/com.wa2port.android/files/wa2/`, makes them readable
for the app, checks their sizes and starts the game. It skips files that are
already there with the right size, so it can be run again after an
interruption. With several devices connected, give the serial shown by
`adb devices` as a second argument. Emulators are ignored unless you give
their serial.

The script was rewritten for this repository and this version has not yet
been run against a device; the manual steps below do the same thing.

**By hand**, instead of the script:

1. `adb install -r app/build/outputs/apk/debug/app-debug.apk`
2. Open the app once on the phone, then close it (it creates its folder).
3. Push the files of the list above, keeping `IC/` and `todokanai/` as
   folders, for example
   `adb push <game folder>/script.pak /sdcard/Android/data/com.wa2port.android/files/wa2/`
   for each file and `adb push <game folder>/IC /sdcard/Android/data/com.wa2port.android/files/wa2/`
   for each folder. (Pushing the whole game folder would also copy the
   Windows files, which are not needed; pushing `IC/` whole also copies the
   patch's `*.BKP` backups there, which the script skips.)
4. `adb shell chmod -R a+rwX /sdcard/Android/data/com.wa2port.android/files/wa2`
   (without this, the app cannot see files pushed by `adb`).

## 4. First launch

Open **WHITE ALBUM 2** on the phone. The title screen shows the game in
English. The app asks for no permission.

## Saves and updates

- Saves are in the app's private storage. **Uninstalling the app deletes
  them.** To keep a copy, see [saves](white-album-2.md#saves).
- To update the app, build again and run `adb install -r` (or the script);
  the game files and saves stay. Use the same computer, or the same debug
  key: Android refuses an update signed with another key, and the only way
  round that is to uninstall, which deletes the saves.

## If something goes wrong

| What you see | Likely cause | What to do |
|---|---|---|
| The app says the game data is not found | Files not in the app's folder, or not readable | Check the folder `/sdcard/Android/data/com.wa2port.android/files/wa2/` holds `script.pak`; run the `chmod` of step 3 |
| The game is in Japanese | `en.pak` missing from the folder on the phone | Apply the patch on the computer and copy `en.pak` |
| No subtitles during roll calls or radio | `todokanai/subtitles` missing | Copy the `todokanai` folder |
| A video plays without sound | Its audio could not be decoded (the patch's subtitled videos need the WMA Pro decoder, which the libraries in this repository include) | Open an issue (see the README) |
| `adb` lists no device, or "unauthorized" | USB debugging off, or prompt not accepted | Turn on USB debugging, reconnect, accept the prompt |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed app was signed with another key (another computer, or upstream's app) | Back up the saves, uninstall, install again |
| The script stops with "Not enough free space" | Less than about 9 GB free on the phone | Free some space |
