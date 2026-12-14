# WHITE ALBUM 2

WHITE ALBUM 2 is a visual novel by Leaf / AQUAPLUS
([VNDB v7771](https://vndb.org/v7771)). This page says which files the
Android app needs, how the English patch is used, where saves go and what is
known not to work or not to have been checked.

## Edition

- **Game**: the Windows edition, in Japanese. VNDB lists the PC releases
  *Introductory Chapter* (2010), *Closing Chapter* (2011, also sold with the
  first part as a set) and *WHITE ALBUM2 EXTENDED EDITION* (2018, which adds
  a bonus disc); all are rated 18+. VNDB lists no official English release
  (checked on 14 December 2026).
- **English**: the fan translation by **Todokanai TL**, a patch applied to
  the PC game. The port was tested with version 1.0.3.0 of the patch
  ("White Album 2 Final Full Patch"). The patch group's FAQ, read on 14
  December 2026, says that the patch works on the Extended Edition and that
  the content that edition adds "is being translated"; whether version
  1.0.3.0 translates any of it was not checked.
- **Tested**: one Windows install of the game with that patch applied. Which
  edition of the game these files correspond to was not recorded, and the
  port has not been tried with an install made from the Extended Edition
  discs.

This repository contains no archive, script, image, sound or video file of
the game or of the patch, and does not say where to get them. The launcher
icon is the one exception (see
[decisions](decisions.md#launcher-icon-kept-from-upstream)); upstream's code
and tests also quote a few lines of the script and list the titles of the
scenes and of the music tracks.

## Files to provide

Your PC game folder, after applying the patch as it explains. The app needs:

| File or folder | From | Needed for |
|---|---|---|
| `script.pak` | game | the Japanese scenario; the app checks for it to recognise a game folder |
| `bak.pak`, `char.pak`, `fnt.pak`, `grp.pak` | game | backgrounds, characters, fonts, pictures |
| `BGM.PAK`, `SE.PAK`, `VOICE.PAK` | game | music, sound effects, voices |
| `mv*.pak` | game; the patch replaces some with subtitled versions | videos |
| `IC/` (its `.pak` files) | game | further archives the engine reads from that folder |
| `en.pak` | patch | the English text, fonts and edited images |
| `todokanai/subtitles` | patch | subtitles for passages without text |

The install script also copies `todokanai/font.png` when it is there. The
Windows files (`WA2.exe`, `WA2_en.exe`, `d3d9.dll`, the installer files) and
the patch's backups of replaced files (`*.BKP`) are not needed. Upstream's
Chinese fan translation files (`ck-gal.pak`, `fon.pak`) are not needed
either; without them, six of upstream's tests that read the Chinese text
fail (see [Android](android.md#tests)).

Size on the phone tested: about 7.9 GB.

## The English patch

- **Text, fonts, images**: read from `en.pak`, which the app searches after
  loose files and before the stock archives, as the patch's `WA2_en.exe`
  does. The English text takes the place of the Japanese one; the app shows
  one language at a time. Without `en.pak` the game runs in Japanese.
- **Subtitles**: `todokanai/subtitles` holds timed lines for passages that
  have sound but no text (roll calls, radio, songs). On
  PC the patch's `d3d9.dll` draws them; here the app draws them itself, at
  the top of the picture. The voices of those passages are played; upstream
  skipped some of them. Format and triggers:
  [changes](changes.md#todokanai-subtitles-and-voices-without-text).
- **Videos**: the patch's subtitled videos have WMA Pro audio, which this
  fork's FFmpeg build decodes.

## Where the app looks for the game

In this order, the first folder that holds a game wins:

1. a folder chosen in the app, if any;
2. the app's own folder, `/sdcard/Android/data/com.wa2port.android/files/wa2/`
   (the target of the in-app import and of `adb push`);
3. `/data/local/tmp/wa2`.

Only the second has been used. Files pushed there by `adb` must be made
readable for the app: `adb shell chmod -R a+rwX
/sdcard/Android/data/com.wa2port.android/files/wa2`. The in-app
*Game Data Folder → Import folder…* screen copies a folder picked with
Android's file picker; it comes from upstream and has not been tried with
the patched files.

## Saves

Saves and settings are in the app's private storage, under `files/`:
`saves/` (save slots), `settings.json` (settings) and `system.json` (data
kept across games, such as gallery unlocks). They are lost if the app is
uninstalled. With a debug build, they can be copied to the computer with:

```bash
adb exec-out run-as com.wa2port.android tar -cf - files/saves files/settings.json files/system.json > wa2-saves.tar
```

(The notes record this command without `files/system.json`; putting a copy
back on the phone has not been tried.) Whether these saves could be used by
the PC game, or the other way round, has not been looked at.

## Known issues and what was not checked

- Checked on the phone (12 November 2026): the title screen, the opening
  movie and the first scene, in English.
- Not recorded as checked on a device: a subtitled video with WMA Pro audio,
  the Todokanai subtitles drawn on screen, the galleries and scene replay
  with the patch, and reading the game to the end.
- The FFmpeg libraries in this repository were rebuilt for publication and
  have not been run on a device (see
  [changes](changes.md#ffmpeg-with-the-wma-pro-decoder)).
- Content added by the Extended Edition has not been tried, and whether the
  tested version of the patch translates it was not checked.
- The app cannot be installed next to upstream's app (same application id).
