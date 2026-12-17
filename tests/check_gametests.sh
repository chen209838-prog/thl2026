#!/usr/bin/env bash
# Derive the expected headless GameTest names from the NeoForge sources and assert
# that every one of them logged a TLN_GAMETEST_PASS line in the run log. This keeps
# the CI expectation list in sync with the code instead of a hand-maintained list.
set -euo pipefail

log="${1:?usage: check_gametests.sh <gametest-log> [source-dir]}"
src="${2:-neoforge/src/main/java/dev/tln/ci}"

if [ ! -f "$log" ]; then
  echo "gametest log not found: $log" >&2
  exit 1
fi
if [ ! -d "$src" ]; then
  echo "source dir not found: $src" >&2
  exit 1
fi

expected=0
missing=0
for file in "$src"/*.java; do
  grep -q '@GameTest' "$file" || continue
  while IFS= read -r name; do
    [ -n "$name" ] || continue
    expected=$((expected + 1))
    if ! grep -Eq "TLN_GAMETEST_PASS ${name}\b" "$log"; then
      echo "MISSING TLN_GAMETEST_PASS ${name} (from $(basename "$file"))" >&2
      missing=$((missing + 1))
    fi
  done < <(grep -oE 'public static void [A-Za-z0-9_]+\(GameTestHelper' "$file" \
             | sed -E 's/.*void ([A-Za-z0-9_]+)\(.*/\1/')
done

if [ "$expected" -eq 0 ]; then
  echo "no @GameTest methods found under $src" >&2
  exit 1
fi
if [ "$missing" -ne 0 ]; then
  echo "$missing of $expected GameTests did not report a pass marker" >&2
  exit 1
fi
echo "All $expected GameTests reported TLN_GAMETEST_PASS"
