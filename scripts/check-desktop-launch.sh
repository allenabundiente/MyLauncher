#!/usr/bin/env bash
# Release gate: install the APK on a running Android emulator, turn desktop mode
# on, launch LYN as the default home app and fail if it crashes. Then run the
# main desktop actions with a crash check after each step:
#   open the dock panel, open DESKTOP SETTINGS, switch page, close
#   open the radial menu, add a CLOCK widget
#   open a window and close it with BACK
#   press HOME as the default home app
#
# Usage: scripts/check-desktop-launch.sh [path/to/app-debug.apk]
# Env:
#   ADB             path to adb (default: adb from PATH, ANDROID_HOME or ANDROID_SDK_ROOT)
#   ANDROID_SERIAL  emulator serial when more than one device is connected
#   LYN_CHECK_WAIT  seconds to wait for LYN to show (default 12)
#   ADB_TIMEOUT     seconds before a single adb command gives up (default 25)
#   LYN_SMOKE       set to 0 to check only the launch, without the action steps (default 1)
#   UI_DUMP_TIMEOUT seconds to wait for one UI screen label (default 8)

set -u

PKG="com.example.lynlauncher"
COMPONENT="$PKG/.MainActivity"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
WAIT="${LYN_CHECK_WAIT:-12}"
ADB_TIMEOUT="${ADB_TIMEOUT:-25}"
SMOKE="${LYN_SMOKE:-1}"
UI_WAIT="${UI_DUMP_TIMEOUT:-8}"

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

TMP_PREFS="$(mktemp)"
trap 'rm -f "$TMP_PREFS"' EXIT

crash_log() {
  run_adb logcat -d -b crash 2>/dev/null | tr -d '\r' || true
}

# Prints the crash log and exits with failure. Used by launch and every smoke step.
fail_crashed() {
  local step="$1"
  local log pid
  log="$(crash_log)"
  pid="$(run_adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' || true)"
  echo
  echo "FAIL: $step"
  echo "LYN process: ${pid:-not running}"
  echo "--- crash log ---"
  if [ -n "$log" ]; then
    echo "$log" | grep -E "FATAL EXCEPTION|Process: |VerifyError|Exception|Caused by" | head -n 10 || true
    echo "..."
    echo "$log" | tail -n 20
  else
    echo "(empty)"
  fi
  echo "--- app log ---"
  run_adb logcat -d 2>/dev/null | grep -E "AndroidRuntime|$PKG" | tail -n 30 || true
  exit 1
}

top_is_lyn() {
  run_adb shell dumpsys activity activities 2>/dev/null |
    grep -m1 topResumedActivity | grep -q "$PKG/"
}

# Fails when LYN crashed, exited, or is not in front. Prints PASS on success.
assert_healthy() {
  local step="$1"
  local log pid
  log="$(crash_log)"
  if echo "$log" | grep -q "$PKG"; then
    fail_crashed "$step: crash in the crash log"
  fi
  pid="$(run_adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' || true)"
  if [ -z "$pid" ]; then
    fail_crashed "$step: LYN process is gone"
  fi
  if ! top_is_lyn; then
    fail_crashed "$step: LYN is not the top app"
  fi
  echo "PASS: $step (pid $pid)"
}

# Returns the current UI hierarchy XML. uiautomator fails while a screen is still animating.
ui_xml() {
  run_adb shell rm -f /sdcard/lyn_ui.xml >/dev/null 2>&1 || true
  run_adb shell uiautomator dump /sdcard/lyn_ui.xml >/dev/null 2>&1 || true
  run_adb exec-out cat /sdcard/lyn_ui.xml 2>/dev/null | tr -d '\r' || true
}

# Escapes a label the same way the uiautomator XML does (for example & becomes &amp;).
xml_escape() {
  printf '%s' "$1" | sed 's/&/\&amp;/g; s/</\&lt;/g; s/>/\&gt;/g; s/"/\&quot;/g'
}

# Finds the bounds of a node with an exact text or content-desc value.
node_bounds() {
  local xml="$1" label="$2" attr="$3"
  local escaped chunk
  escaped="$(xml_escape "$label")"
  chunk="$(printf '%s' "$xml" | sed 's/<node /\n<node /g' |
    grep -F -e "$attr=\"$label\"" -e "$attr=\"$escaped\"" | head -n 1 || true)"
  if [ -n "$chunk" ]; then
    printf '%s' "$chunk" |
      sed -nE 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/p' |
      head -n 1
  fi
}

# A slow software emulator can show an Android "isn't responding" dialog over LYN.
# Taps Wait so the system dialog does not hide the LYN screen. Returns 0 after a tap.
handle_system_dialog() {
  local xml="$1" bounds x1 y1 x2 y2
  if printf '%s' "$xml" | grep -q "isn't responding"; then
    bounds="$(node_bounds "$xml" "Wait" "text")"
    if [ -n "$bounds" ]; then
      read -r x1 y1 x2 y2 <<< "$bounds"
      run_adb shell input tap "$(( (x1 + x2) / 2 ))" "$(( (y1 + y2) / 2 ))" >/dev/null 2>&1
      sleep 1
      return 0
    fi
  fi
  return 1
}

# Waits for a visible label and taps its center. Checks for a crash on every try.
wait_tap() {
  local label="$1"
  local attr="${2:-text}"
  local tries="${3:-$UI_WAIT}"
  local i=0 xml bounds x1 y1 x2 y2
  while [ "$i" -lt "$tries" ]; do
    if crash_log | grep -q "$PKG"; then
      fail_crashed "crash while waiting for '$label'"
    fi
    [ "$(run_adb get-state 2>/dev/null | tr -d '\r' || true)" = "device" ] ||
      fail "The emulator stopped responding while waiting for '$label'."
    xml="$(ui_xml)"
    if handle_system_dialog "$xml"; then
      i=$((i + 1))
      continue
    fi
    bounds="$(node_bounds "$xml" "$label" "$attr")"
    if [ -z "$bounds" ] && [ "$attr" = "text" ]; then
      bounds="$(node_bounds "$xml" "$label" "content-desc")"
    fi
    if [ -n "$bounds" ]; then
      read -r x1 y1 x2 y2 <<< "$bounds"
      run_adb shell input tap "$(( (x1 + x2) / 2 ))" "$(( (y1 + y2) / 2 ))" >/dev/null 2>&1
      sleep 1
      # A tap that closes the app would otherwise wait for the next label and hide the cause.
      if crash_log | grep -q "$PKG"; then
        fail_crashed "crash after tapping '$label'"
      fi
      return 0
    fi
    sleep 1
    i=$((i + 1))
  done
  fail "Could not find '$label' on the screen."
}

# Waits until a visible label shows. Checks for a crash on every try.
wait_text() {
  local label="$1"
  local attr="${2:-text}"
  local tries="${3:-$UI_WAIT}"
  local i=0 xml bounds
  while [ "$i" -lt "$tries" ]; do
    if crash_log | grep -q "$PKG"; then
      fail_crashed "crash while waiting for '$label'"
    fi
    [ "$(run_adb get-state 2>/dev/null | tr -d '\r' || true)" = "device" ] ||
      fail "The emulator stopped responding while waiting for '$label'."
    xml="$(ui_xml)"
    if handle_system_dialog "$xml"; then
      i=$((i + 1))
      continue
    fi
    bounds="$(node_bounds "$xml" "$label" "$attr")"
    if [ -n "$bounds" ]; then
      return 0
    fi
    sleep 1
    i=$((i + 1))
  done
  fail "The screen never showed '$label'."
}

# Reads one string value from LYN's SharedPreferences, with XML escapes decoded.
prefs_value() {
  local key="$1"
  run_adb exec-out run-as "$PKG" cat shared_prefs/lyn_prefs.xml 2>/dev/null | tr -d '\r' |
    sed -n "s:.*<string name=\"$key\">\(.*\)</string>.*:\1:p" | head -n 1 |
    sed 's/&quot;/"/g; s/&lt;/</g; s/&gt;/>/g; s/&amp;/\&/g'
}

# Waits until the saved desktop_windows value matches a pattern. Prefs are written
# in the background, so one fixed sleep is not always enough on a slow emulator.
wait_window_state() {
  local pattern="$1" message="$2" tries="${3:-$UI_WAIT}"
  local i=0 windows
  while [ "$i" -lt "$tries" ]; do
    windows="$(prefs_value "desktop_windows")"
    if printf '%s' "$windows" | grep -qE "$pattern"; then
      return 0
    fi
    sleep 1
    i=$((i + 1))
  done
  fail "$message"
}

[ -f "$APK" ] || fail "APK not found at $APK. Run ./gradlew assembleDebug first."

STATE="$(run_adb get-state 2>&1 | tr -d '\r' || true)"
[ "$STATE" = "device" ] || fail "No running emulator or device found ($STATE). Start an emulator and run again."
BOOTED="$(run_adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
[ "$BOOTED" = "1" ] || fail "The emulator is still booting. Wait until it finishes and run again."

# Turn off system animations so software emulators are faster and more stable.
run_adb shell settings put global window_animation_scale 0 >/dev/null 2>&1 || true
run_adb shell settings put global transition_animation_scale 0 >/dev/null 2>&1 || true
run_adb shell settings put global animator_duration_scale 0 >/dev/null 2>&1 || true

echo "APK: $APK"
echo "Installing..."
run_adb uninstall "$PKG" >/dev/null 2>&1 || true
INSTALL_OUT="$(run_adb install "$APK" 2>&1 | tr -d '\r' || true)"
case "$INSTALL_OUT" in
  *Success*) ;;
  *) fail "adb install failed: $INSTALL_OUT" ;;
esac

# Clean LYN prefs with desktop mode on, the Cyber Glass desktop add-on on and
# SOLID effects with performance mode. The smoke test checks the desktop actions
# and crashes; the lighter effect path keeps software emulators stable.
cat > "$TMP_PREFS" <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="desktop_mode_on" value="true" />
    <string name="design_effect_preset">solid</string>
    <string name="cyber_glass">{&quot;desktopOn&quot;:true,&quot;performance&quot;:true}</string>
</map>
XML

run_adb push "$TMP_PREFS" /data/local/tmp/lyn_check_prefs.xml >/dev/null 2>&1 || fail "Could not copy the test prefs to the emulator."
if ! run_adb shell "run-as $PKG sh -c 'mkdir -p shared_prefs && cp /data/local/tmp/lyn_check_prefs.xml shared_prefs/lyn_prefs.xml && chmod 660 shared_prefs/lyn_prefs.xml'" >/dev/null 2>&1; then
  run_adb shell rm -f /data/local/tmp/lyn_check_prefs.xml >/dev/null 2>&1 || true
  fail "Could not write the test prefs. Use a debuggable APK."
fi
run_adb shell rm -f /data/local/tmp/lyn_check_prefs.xml >/dev/null 2>&1 || true

# Make LYN the default home app, so the HOME key test uses the real launcher path.
HOME_SET=0
if run_adb shell cmd role add-role-holder android.app.role.HOME "$PKG" >/dev/null 2>&1; then
  if run_adb shell cmd role get-role-holders android.app.role.HOME 2>/dev/null | tr -d '\r' | grep -q "$PKG"; then
    HOME_SET=1
  fi
fi
if [ "$HOME_SET" -ne 1 ]; then
  if run_adb shell cmd package set-home-activity "$COMPONENT" >/dev/null 2>&1; then
    HOME_SET=1
  fi
fi
[ "$HOME_SET" -eq 1 ] || fail "Could not set LYN as the default home app on the emulator."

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
  if crash_log | grep -q "$PKG"; then
    CRASHED=1
    break
  fi
  if top_is_lyn; then
    RESUMED=1
    sleep 3
    break
  fi
done

if [ "$CRASHED" -eq 1 ] || crash_log | grep -q "$PKG" || [ "$RESUMED" -ne 1 ]; then
  fail_crashed "LYN crashed or did not stay open in desktop mode."
fi
assert_healthy "LYN opened in desktop mode and stayed open"

if [ "$SMOKE" = "1" ]; then
  echo "Smoke testing desktop actions..."

  # 1. Dock panel -> DESKTOP SETTINGS -> DOCK & WIDGETS page -> close.
  wait_tap "LYN panel" "content-desc"
  wait_tap "DESKTOP SETTINGS"
  wait_text "GENERAL"
  wait_tap "DOCK & WIDGETS"
  wait_text "DOCK LOOK"
  assert_healthy "desktop settings popup opened and changed to DOCK & WIDGETS"
  wait_tap "CLOSE"
  assert_healthy "desktop settings popup closed"

  # 2. Radial menu -> ADD WIDGET -> add CLOCK -> the widget is saved.
  run_adb shell input keycombination KEYCODE_CTRL_LEFT KEYCODE_R >/dev/null 2>&1
  wait_text "Radial menu. Tap to close." "content-desc"
  wait_tap "ADD WIDGET shortcut" "content-desc"
  wait_text "CLOCK"
  wait_tap "CLOCK"
  sleep 1
  if ! prefs_value "desktop_widgets" | grep -q '"type":"clock"'; then
    fail "The CLOCK widget was not saved after ADD WIDGET."
  fi
  assert_healthy "radial menu opened and added a CLOCK widget"

  # 3. Open the SETTINGS window, then close it with BACK.
  wait_tap "LYN panel" "content-desc"
  wait_tap "SETTINGS"
  wait_window_state '"panel":"settings"[^}]*"open":true' "The SETTINGS window did not open in desktop mode."
  wait_text "Search settings"
  assert_healthy "desktop SETTINGS window opened"
  # BACK never leaves desktop mode, so a second press is safe. Some emulator builds
  # drop the first BACK right after a window opens.
  run_adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1
  sleep 1
  run_adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1
  wait_window_state '"panel":"settings"[^}]*"open":false' "The SETTINGS window did not close with BACK."
  assert_healthy "desktop window closed with BACK"

  # 4. HOME key as the default home app keeps LYN in desktop mode.
  run_adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1
  sleep 2
  PREFS="$(run_adb exec-out run-as "$PKG" cat shared_prefs/lyn_prefs.xml 2>/dev/null | tr -d '\r')"
  if ! printf '%s' "$PREFS" | grep -q 'name="desktop_mode_on" value="true"'; then
    fail "Desktop mode turned off after HOME."
  fi
  assert_healthy "HOME key opened LYN as the default home app in desktop mode"
fi

echo "PASS: LYN passed the pre-release check."
