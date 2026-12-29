#!/usr/bin/env bash
# Method-size guard: fails when one app method is close to the size that made
# Android's runtime reject DesktopScreen with a VerifyError in 0.23.4
# (that method had 35,844 code units and 367 registers).
#
# Usage: scripts/check-method-size.sh [path/to/app.apk]
# Env:
#   MAX_CODE_UNITS  fail above this many 16-bit code units per method (default 32000)
#   MAX_REGISTERS   fail above this many registers per method (default 384)
#   DEXDUMP         path to dexdump (default: newest under ANDROID_HOME/build-tools or PATH)
#   ANDROID_HOME    Android SDK folder, used to find dexdump
#   ANDROID_SDK_ROOT  Android SDK folder when ANDROID_HOME is not set

set -u

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
MAX_CODE_UNITS="${MAX_CODE_UNITS:-32000}"
MAX_REGISTERS="${MAX_REGISTERS:-384}"

fail() {
  echo "FAIL: $*" >&2
  exit 1
}

[ -f "$APK" ] || fail "APK not found at $APK. Build it first."
APK="$(cd "$(dirname "$APK")" && pwd)/$(basename "$APK")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "${DEXDUMP:-}" ]; then
  if [ -n "$SDK" ] && [ -d "$SDK/build-tools" ]; then
    DEXDUMP="$(find "$SDK/build-tools" -maxdepth 2 -type f -name dexdump 2>/dev/null | sort -V | tail -n 1)"
  fi
  if [ -z "${DEXDUMP:-}" ] && command -v dexdump >/dev/null 2>&1; then
    DEXDUMP="$(command -v dexdump)"
  fi
fi
[ -n "${DEXDUMP:-}" ] && [ -x "$DEXDUMP" ] ||
  fail "dexdump not found. Set ANDROID_HOME or DEXDUMP."
command -v unzip >/dev/null 2>&1 || fail "unzip not found."

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
(cd "$TMP" && unzip -q "$APK" 'classes*.dex') || fail "Could not read dex files from $APK."

METHODS="$TMP/methods.tsv"
: > "$METHODS"
DEX_COUNT=0
for dex in "$TMP"/classes*.dex; do
  [ -f "$dex" ] || continue
  DEX_COUNT=$((DEX_COUNT + 1))
  name="$(basename "$dex")"
  "$DEXDUMP" "$dex" > "$TMP/dump.txt" 2>/dev/null || fail "dexdump failed on $name."
  awk -v dex="$name" '
    /^  Class descriptor  :/ {
      cls = $0
      sub(/^  Class descriptor  : .L/, "", cls)
      sub(/;.$/, "", cls)
      gsub(/\//, ".", cls)
      method = ""; regs = ""
    }
    /^      name          :/ {
      method = $0
      sub(/^      name          : ./, "", method)
      sub(/.[ ]*$/, "", method)
    }
    /^      registers     :/ { regs = $NF }
    /^      insns size    :/ {
      units = $4
      if (method != "" && units + 0 > 0) {
        print units "\t" regs "\t" cls "." method "\t" dex
      }
    }
  ' "$TMP/dump.txt" >> "$METHODS"
done
[ "$DEX_COUNT" -gt 0 ] || fail "No classes*.dex found in $APK."
[ -s "$METHODS" ] || fail "No methods found in $APK."

echo "APK: $APK"
echo "Limits: $MAX_CODE_UNITS code units, $MAX_REGISTERS registers per method"
echo "Largest methods:"
sort -k1,1nr "$METHODS" | head -n 10 | awk -F '\t' '{
  printf "  %6d code units  %3d registers  %s (%s)\n", $1, $2, $3, $4
}'

BAD="$(awk -F '\t' -v u="$MAX_CODE_UNITS" -v r="$MAX_REGISTERS" \
  '$1 + 0 > u || $2 + 0 > r { print }' "$METHODS" | sort -k1,1nr)"
if [ -n "$BAD" ]; then
  echo
  echo "FAIL: methods over the safe size limit:"
  printf '%s\n' "$BAD" | awk -F '\t' '{
    printf "  %6d code units  %3d registers  %s (%s)\n", $1, $2, $3, $4
  }'
  echo "Split the method into smaller composables or helper functions."
  exit 1
fi

echo "PASS: every method is inside the size limit."
