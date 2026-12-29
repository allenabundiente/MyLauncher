#!/usr/bin/env bash
# Pre-release check: install the debug APK on a running Android emulator, turn
# desktop mode on, launch LYN and fail if it crashes at launch (for example a
# runtime VerifyError like in 0.23.4).
#
# Usage: scripts/check-desktop-launch.sh [path/to/app-debug.apk]
# Env:
#   ADB             path to adb (default: adb from PATH, ANDROID_HOME or ANDROID_SDK_ROOT)
#   ANDROID_SERIAL  emulator serial when more than one device is connected
#   LYN_CHECK_WAIT  seconds to wait for LYN to show (default 12)
#   ADB_TIMEOUT     seconds before a single adb command gives up (default 25)

set -u

PKG="com.example.lynlauncher"
COMPONENT="$PKG/.MainActivity"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
WAIT="${LYN_CHECK_WAIT:-12}"
ADB_TIMEOUT="${ADB_TIMEOUT:-25}"

fail() {
  echo "FAIL: $*" >&2
  exit 1
}

if [ -z "${ADB:-}" ]; then
  if command -v adb >/dev/null 2>&1; then
    ADB="$(command -v adb)"
  elif [ -n "${ANDROID_HOME:-}" ] && [ -x "$ANDROID_HOME/platform-tools/adb" ]; then
    ADB="$ANDROID_HOME/platform-tools/adb"
  elif [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -x "$ANDROID_SDK_ROOT/platform-tools/adb" ]; then
    ADB="$ANDROID_SDK_ROOT/platform-tools/adb"
  else
    fail "adb not found. Set ANDROID_HOME or add adb to PATH."
  fi
fi

ADB_ARGS=("$ADB")
if [ -n "${ANDROID_SERIAL:-}" ]; then
  ADB_ARGS+=(-s "$ANDROID_SERIAL")
fi

HAVE_TIMEOUT=0
if command -v timeout >/dev/null 2>&1; then
  HAVE_TIMEOUT=1
fi

# One adb call with a time limit, so the script cannot hang when the emulator stops.
run_adb() {
  if [ "$HAVE_TIMEOUT" -eq 1 ]; then
    timeout "$ADB_TIMEOUT" "${ADB_ARGS[@]}" "$@"
  else
    "${ADB_ARGS[@]}" "$@"
  fi
}

[ -f "$APK" ] || fail "APK not found at $APK. Run ./gradlew assembleDebug first."

STATE="$(run_adb get-state 2>&1 | tr -d '\r' || true)"
[ "$STATE" = "device" ] || fail "No running emulator or device found ($STATE). Start an emulator and run again."
BOOTED="$(run_adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
[ "$BOOTED" = "1" ] || fail "The emulator is still booting. Wait until it finishes and run again."

echo "APK: $APK"
echo "Installing..."
run_adb uninstall "$PKG" >/dev/null 2>&1 || true
INSTALL_OUT="$(run_adb install "$APK" 2>&1 | tr -d '\r' || true)"
case "$INSTALL_OUT" in
  *Success*) ;;
  *) fail "adb install failed: $INSTALL_OUT" ;;
esac

# Clean LYN prefs with desktop mode on and the Cyber Glass desktop add-on on.
TMP_PREFS="$(mktemp)"
trap 'rm -f "$TMP_PREFS"' EXIT
cat > "$TMP_PREFS" <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="desktop_mode_on" value="true" />
    <string name="cyber_glass">{&quot;desktopOn&quot;:true}</string>
</map>
XML

run_adb push "$TMP_PREFS" /data/local/tmp/lyn_check_prefs.xml >/dev/null 2>&1 || fail "Could not copy the test prefs to the emulator."
if ! run_adb shell "run-as $PKG sh -c 'mkdir -p shared_prefs && cp /data/local/tmp/lyn_check_prefs.xml shared_prefs/lyn_prefs.xml && chmod 660 shared_prefs/lyn_prefs.xml'" >/dev/null 2>&1; then
  run_adb shell rm -f /data/local/tmp/lyn_check_prefs.xml >/dev/null 2>&1 || true
  fail "Could not write the test prefs. Use a debuggable debug APK."
fi
run_adb shell rm -f /data/local/tmp/lyn_check_prefs.xml >/dev/null 2>&1 || true

run_adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
run_adb logcat -c >/dev/null 2>&1 || true
run_adb logcat -b crash -c >/dev/null 2>&1 || true

echo "Launching LYN with desktop mode on..."
START_OUT="$(run_adb shell am start -W -n "$COMPONENT" 2>&1 | tr -d '\r' || true)"
echo "$START_OUT" | grep -q "Status: ok" || echo "$START_OUT"

CRASHED=0
RESUMED=0
ELAPSED=0
while [ "$ELAPSED" -lt "$WAIT" ]; do
  sleep 1
  ELAPSED=$((ELAPSED + 1))
  CRASH_LOG="$(run_adb logcat -d -b crash 2>/dev/null || true)"
  if echo "$CRASH_LOG" | grep -q "$PKG"; then
    CRASHED=1
    break
  fi
  if run_adb shell dumpsys activity activities 2>/dev/null | grep -m1 topResumedActivity | grep -q "$PKG/"; then
    RESUMED=1
    sleep 3
    break
  fi
done

CRASH_LOG="$(run_adb logcat -d -b crash 2>/dev/null || true)"
PID="$(run_adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' || true)"

if [ "$CRASHED" -eq 1 ] || echo "$CRASH_LOG" | grep -q "$PKG" || [ "$RESUMED" -ne 1 ] || [ -z "$PID" ]; then
  echo
  echo "FAIL: LYN crashed or did not stay open in desktop mode."
  echo "LYN process: ${PID:-not running}"
  echo "--- crash log ---"
  if [ -n "$CRASH_LOG" ]; then
    echo "$CRASH_LOG" | grep -E "FATAL EXCEPTION|Process: |VerifyError|Exception|Caused by" | head -n 10
    echo "..."
    echo "$CRASH_LOG" | tail -n 20
  else
    echo "(empty)"
  fi
  echo "--- app log ---"
  run_adb logcat -d 2>/dev/null | grep -E "AndroidRuntime|$PKG" | tail -n 30 || true
  exit 1
fi

echo "PASS: LYN opened in desktop mode and stayed open (pid $PID)."
