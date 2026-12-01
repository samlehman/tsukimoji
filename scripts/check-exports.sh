#!/usr/bin/env bash
# Checks that the JavaScript, Python and Ruby libraries give byte-identical
# calendar exports (CSV, JSON, text and iCalendar) over a long range, with
# and without options. Run from anywhere: bash scripts/check-exports.sh
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT

# name | JavaScript call | Python call | Ruby call
cases=(
  'csv|calendarCSV("2020", "2031")|calendar_csv("2020", "2031")|calendar_csv("2020", "2031")'
  'csv-faces|calendarCSV("2026", { faces: true })|calendar_csv("2026", faces=True)|calendar_csv("2026", faces: true)'
  'json|calendarJSON("2020", "2031")|calendar_json("2020", "2031")|calendar_json("2020", "2031")'
  'text|calendarText("2020", "2031")|calendar_text("2020", "2031")|calendar_text("2020", "2031")'
  'text-monday|calendarText("2026", { weekStart: "monday", numbers: false })|calendar_text("2026", week_start="monday", numbers=False)|calendar_text("2026", week_start: :monday, numbers: false)'
  'ics|calendarICS("2020", "2031", { faces: true })|calendar_ics("2020", "2031", faces=True)|calendar_ics("2020", "2031", faces: true)'
)

failed=0
for c in "${cases[@]}"; do
  IFS='|' read -r name js py rb <<<"$c"
  node -e "process.stdout.write(require(process.argv[1]).$js)" "$root/npm/index.js" >"$out/$name.js"
  PYTHONPATH="$root/python/src" python -c "import sys, tsukimoji as t; sys.stdout.buffer.write(t.$py.encode())" >"$out/$name.py"
  ruby -I"$root/ruby/lib" -rtsukimoji -e "\$stdout.binmode; print Tsukimoji.$rb" >"$out/$name.rb"
  if cmp -s "$out/$name.js" "$out/$name.py" && cmp -s "$out/$name.js" "$out/$name.rb"; then
    echo "same: $name ($(wc -c <"$out/$name.js") bytes)"
  else
    echo "DIFFERENT: $name"
    diff "$out/$name.js" "$out/$name.py" | head -5 || true
    diff "$out/$name.js" "$out/$name.rb" | head -5 || true
    failed=1
  fi
done
exit $failed
