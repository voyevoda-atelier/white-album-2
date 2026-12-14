#!/usr/bin/env bash
# Installs the WHITE ALBUM 2 Android app on a device over adb and copies the game files to it.
#
#   tools/install-on-device.sh <game-folder>            # the only connected phone/tablet (emulators ignored)
#   tools/install-on-device.sh <game-folder> <serial>   # a specific device from `adb devices`
#
# <game-folder>: your PC install of WHITE ALBUM 2 with the Todokanai English patch applied
# (script.pak, en.pak, the other .pak files, IC/*.pak, todokanai/subtitles). Nothing in it is changed.
#
# Variables: APK (default: app/build/outputs/apk/debug/app-debug.apk, built by
# `./gradlew :app:assembleDebug`), ADB (default: adb from PATH, else $ANDROID_HOME/platform-tools/adb).
#
# USB debugging must be enabled on the device; root is not needed. The files are pushed into the
# app's own folder, then made readable for the app (files pushed by adb belong to `shell` and the app
# cannot see them otherwise). The script can be run again: it only copies what is missing or has a
# different size.
set -euo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GAME_ARG="${1:-}"
[[ -n "$GAME_ARG" ]] || { sed -n '2,5p' "${BASH_SOURCE[0]}" >&2; exit 2; }
GAME="$(cd "$GAME_ARG" && pwd)"
APK="${APK:-$REPO/app/build/outputs/apk/debug/app-debug.apk}"
PKG=com.wa2port.android
DEST="/sdcard/Android/data/$PKG/files/wa2"
if [[ -z "${ADB:-}" ]]; then
  ADB="$(command -v adb || true)"
  [[ -n "$ADB" ]] || ADB="${ANDROID_HOME:-}/platform-tools/adb"
fi
NEED_KB=$((9 * 1024 * 1024)) # about 7.9 GB of data, plus some headroom

[[ -x "$ADB" ]] || { echo "adb not found ($ADB): set ADB=/path/to/adb" >&2; exit 1; }
[[ -f "$APK" ]] || { echo "APK not found: $APK (build it with ./gradlew :app:assembleDebug or set APK=...)" >&2; exit 1; }
[[ -f "$GAME/script.pak" ]] || { echo "No script.pak in $GAME: this is not a WHITE ALBUM 2 folder" >&2; exit 1; }
[[ -f "$GAME/en.pak" ]] || echo "Warning: no en.pak in $GAME, the game will be in Japanese." >&2

SERIAL="${2:-}"
if [[ -z "$SERIAL" ]]; then
  CANDIDATES=()
  while read -r s state _; do
    [[ "$state" == "device" && "$s" != emulator-* ]] && CANDIDATES+=("$s")
  done < <("$ADB" devices | tail -n +2)
  if [[ ${#CANDIDATES[@]} -ne 1 ]]; then
    echo "Expected exactly one authorised device, found ${#CANDIDATES[@]}" >&2
    "$ADB" devices -l >&2
    echo "Enable USB debugging and accept the prompt on the device, or pass the serial as the second argument." >&2
    exit 1
  fi
  SERIAL="${CANDIDATES[0]}"
fi
adb() { "$ADB" -s "$SERIAL" "$@"; }

echo "== Device: $SERIAL ($(adb shell getprop ro.product.model | tr -d '\r'), Android $(adb shell getprop ro.build.version.release | tr -d '\r'), $(adb shell getprop ro.product.cpu.abi | tr -d '\r'))"
FREE_KB="$(adb shell df -k /sdcard | tail -1 | awk '{print $4}' | tr -d '\r')"
echo "== Free space: $((FREE_KB / 1024 / 1024)) GB"
if [[ "$FREE_KB" -lt "$NEED_KB" ]] && ! adb shell "[ -f $DEST/VOICE.PAK ]"; then
  echo "Not enough free space (about 9 GB needed)." >&2; exit 1
fi

echo "== Installing $(basename "$APK")"
adb install -r "$APK" | tail -1

# The app must create its files/ folder itself, otherwise the folder belongs to `shell`.
echo "== First launch (creates the app's folder)"
adb shell am start -n "$PKG/.MainActivity" >/dev/null
for _ in 1 2 3 4 5 6 7 8 9 10; do
  adb shell "[ -d /sdcard/Android/data/$PKG/files ]" && break
  sleep 1
done
adb shell "[ -d /sdcard/Android/data/$PKG/files ]" || { echo "The app did not create its folder; open it once by hand, then run this again." >&2; exit 1; }
adb shell am force-stop "$PKG"

echo "== Copying the game files to $DEST"
adb shell "mkdir -p $DEST/IC $DEST/todokanai"
FILES=()
shopt -s nullglob nocaseglob
for f in "$GAME"/*.pak "$GAME"/IC/*.pak; do FILES+=("$f"); done
shopt -u nocaseglob
[[ -f "$GAME/todokanai/subtitles" ]] && FILES+=("$GAME/todokanai/subtitles")
[[ -f "$GAME/todokanai/font.png" ]] && FILES+=("$GAME/todokanai/font.png")
N=0; SKIPPED=0
LOG="$(mktemp)"; trap 'rm -f "$LOG"' EXIT
for f in "${FILES[@]}"; do
  rel="${f#"$GAME"/}"
  size="$(stat -c %s "$f" 2>/dev/null || stat -f %z "$f")"
  have="$(adb shell "stat -c %s '$DEST/$rel' 2>/dev/null" | tr -d '\r' || true)"
  if [[ "$have" == "$size" ]]; then SKIPPED=$((SKIPPED + 1)); continue; fi
  printf '   %-22s %6d MB\n' "$rel" $((size / 1024 / 1024))
  adb push "$f" "$DEST/$rel" >/dev/null 2>"$LOG" || { cat "$LOG" >&2; exit 1; }
  N=$((N + 1))
done
echo "== $N file(s) copied, $SKIPPED already there"

echo "== Making the files readable for the app"
adb shell "chmod -R a+rwX $DEST"

echo "== Checking"
BAD=0
for f in "${FILES[@]}"; do
  rel="${f#"$GAME"/}"
  size="$(stat -c %s "$f" 2>/dev/null || stat -f %z "$f")"
  have="$(adb shell "stat -c %s '$DEST/$rel' 2>/dev/null" | tr -d '\r' || true)"
  [[ "$have" == "$size" ]] || { echo "   MISMATCH $rel (device: ${have:-missing}, expected: $size)"; BAD=$((BAD + 1)); }
done
[[ "$BAD" -eq 0 ]] || { echo "$BAD file(s) not copied correctly; run the script again." >&2; exit 1; }
echo "   ${#FILES[@]} files match"

adb shell am start -n "$PKG/.MainActivity" >/dev/null
echo "== Done. The game is starting on the device."
