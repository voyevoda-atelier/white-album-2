# WHITE ALBUM 2 port: documentation

This folder explains what was done to make the PC visual novel WHITE ALBUM 2
playable in English on a phone, and why. It is written for players who want
to install the game, for people who want to port another visual novel, and
for anyone curious about how this one works. The rest of `docs/` belongs to
the upstream project, wa2port, and is mostly written in Chinese
(`docs/WA2_LSCR_Spec.md` is in English).

The project is an unofficial fan project. The repository contains no file of
the game or of the English patch, apart from the launcher icon inherited
from upstream ([decisions](decisions.md#launcher-icon-kept-from-upstream)):
every page assumes you have your own copy of the game, with the Todokanai
English patch applied to it.

## Why

WHITE ALBUM 2 ([VNDB v7771](https://vndb.org/v7771)) is a visual novel by
Leaf / AQUAPLUS, released in Japanese for Windows in two parts, *Introductory
Chapter* (2010) and *Closing Chapter* (2011), later adapted for PlayStation 3
and PlayStation Vita, and re-released on PC as *WHITE ALBUM2 EXTENDED
EDITION* (2018). VNDB lists no official English release; the complete fan
translation is the one by Todokanai TL (its release covering the whole
game, Coda included, is dated 2021 on VNDB), which patches the Windows
edition. This port reads that patch, so that a long, text-heavy game can be
read in English on a phone.

The phone is, for the author, the best format for reading a visual novel.
wa2port already ran the game's Japanese PC files on Android, so the shortest
path was to teach it the English patch.

The author has been a full-stack developer for about ten years and has very little
free time; working with an AI assistant is what makes hobby ports like this
one possible. Everything is published so that others can use it and build on
it: issues and pull requests are welcome.

## Scope

| Game | Edition this port targets | Status |
|---|---|---|
| WHITE ALBUM 2 | A Windows install of the game with the Todokanai English patch applied (tested with patch version 1.0.3.0) | Starts and plays in English on Android; title screen, opening movie and first scene checked on a phone |

**Platforms:** Android (tested on a foldable phone, Android 17, arm64, and on
an Android 14 emulator for the data copy, see below). iOS has not been
attempted.

## Using the port

- [Getting started](getting-started.md): from this repository and your
  patched copy of the game to the game running on a phone, step by step.
- [WHITE ALBUM 2](white-album-2.md): the edition, the files to provide, the
  English patch and its subtitles, saves, known issues.

## Engine and platform

- [The engine](#the-engine) (below): what wa2port is and what this port
  learned about the English patch's files.
- [Changes](changes.md): one chapter per change, with the symptom, the
  cause, the fix, the files and the commit.
- [Decisions](decisions.md): the choices made along the way, with their
  reasons and consequences.
- [Android](android.md): building the APK, where the app looks for the game,
  saves, testing.

## The engine

The PC game runs on Leaf's own engine (`WA2.exe`). Upstream
[wa2port](https://github.com/codescv/wa2port), by Chi Zhang, is a
reimplementation of that engine, which its author describes as clean-room,
in Kotlin, with C for video decoding
(FFmpeg through JNI). It is split into two Gradle modules: `:core`, a plain
JVM library (archives, images, text, the script virtual machine, the engine
state, galleries) with its own unit tests, and `:app`, the Android app
(Jetpack Compose interface, stage drawing, audio, video).

Upstream documented the formats it decoded, in Chinese, in
[`docs/reverse-engineering.md`](../reverse-engineering.md) and in English in
[`docs/WA2_LSCR_Spec.md`](../WA2_LSCR_Spec.md): `KCAP` archives (with LZSS
compression), `LAC` audio archives, TGA and BMP images, `.AMP` colour
tables, the font cell map, and the `LSCR` bytecode of the `.bnr` scenario
programs with their `.txt` texts. Videos are ASF files (WMV3 video).
Upstream targets the Japanese PC files and the Chinese fan translation
(CK-GAL), and shows them side by side.

What this port found out about the files of the Todokanai English patch:

- `en.pak` is an ordinary `KCAP` archive in which some index rows are not
  files but **directory markers** (their flag is `0xCCCCCCCC`): the files
  that follow a marker belong to that directory (`bak/`, `fnt/`, `grp/`,
  `script/`) until the next one. The patch's own executable, `WA2_en.exe`,
  looks there before the stock archives, and so does this port.
- The patch re-split some scenes, so its `.bnr` programs and `.txt` texts
  must be paired with each other, not with the Japanese ones.
- In the English text, `~` stands for a comma, because `0x2C` (the comma)
  separates tokens in the engine's text format.
- The patch's glyph atlas is a 32-bit image with the shadow drawn in, where
  the stock atlases are 8-bit.
- The subtitles for passages without text are a separate text file,
  `todokanai/subtitles`, drawn on PC by a `d3d9.dll` that the patch
  installs. Its format is described in [changes](changes.md#todokanai-subtitles-and-voices-without-text).
- The patch's subtitled videos carry WMA Pro audio, which the stock videos
  do not.

## How the work was done

The port was done in November 2026 as a personal hobby project. Its author
chose what to port, provided the game and made the decisions recorded in
[decisions](decisions.md); the checks on a device listed in these pages were
made on the author's phone (the copy of the game data was first worked out
on an emulator). An AI assistant did much of the investigation and wrote most
of the changes, the tool and the documentation, under the author's direction. The changes were
made on 12 and 13 November 2026; the first build was tried on an Android 14
emulator, then installed on the phone on 12 November. They were committed
in this form on 29 November 2026. The
**Checked** line of each [change](changes.md) says where that change was
verified. Every page says what was verified and what was not.

Neither upstream (at `48ea134`) nor this fork has continuous integration;
builds are made and tested by hand.
