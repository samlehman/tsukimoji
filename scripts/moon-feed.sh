#!/usr/bin/env bash
# Writes the moon-phase calendar feed that the web page's "Add to Google
# Calendar" button subscribes to: every new moon, quarter and full moon from
# 2024 to 2045, as iCalendar. Regenerate it with a later end year before then.
#   bash scripts/moon-feed.sh ../samlehman.github.io/tsukimoji/moon-phases.ics
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
node -e 'process.stdout.write(require(process.argv[1]).calendarICS("2024", "2045"))' \
  "$root/npm/index.js" >"${1:?usage: moon-feed.sh OUTPUT.ics}"
