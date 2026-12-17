<p align="center">
  <img src="logo.png" alt="tsukiMOJi logo: the kanji 月 on a white and green armoured plate, surrounded by rings of moon phases, next to the name tsukiMOJi in brush lettering" width="640">
</p>

# 🌕 tsukiMOJi

[![npm](https://img.shields.io/npm/v/tsukimoji)](https://www.npmjs.com/package/tsukimoji)
[![PyPI](https://img.shields.io/pypi/v/tsukimoji)](https://pypi.org/project/tsukimoji/)
[![Gem](https://img.shields.io/gem/v/tsukimoji)](https://rubygems.org/gems/tsukimoji)
[![Tests](https://github.com/samlehman/tsukimoji/actions/workflows/test.yml/badge.svg)](https://github.com/samlehman/tsukimoji/actions/workflows/test.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](#license)

**Moon phase emoji for any date.** 月 (*tsuki*, "moon") + *moji*, as in emoji.
In Japanese, tsukiMOJi is written in hiragana: **つきもじ**.

tsukiMOJi is a tiny, dependency-free library that tells you what the moon looks
like at any moment, as an emoji, a phase name, the moon's age in days, and how
much of it is lit. It is available for **JavaScript/TypeScript**, **Python**, and
**Ruby**, with the same algorithm and results in each.

```
🌑 → 🌒 → 🌓 → 🌔 → 🌕 → 🌖 → 🌗 → 🌘
```

## Try it

- **In your browser:** [samlehman.github.io/tsukimoji](https://samlehman.github.io/tsukimoji/)
  shows the moon for any date, a month calendar, and downloads as CSV, JSON,
  text or iCalendar. It runs the npm package. You can also subscribe to the
  moon phases in Google, Apple or Outlook Calendar from there.
- **On Android:** [`android/`](android/) is a home-screen widget app with three
  widgets (Moon, Moon details and Moon calendar), a Moon faces switch and
  English or 日本語 phase names. It isn't in the Play Store yet; build it with
  the steps under [Development](#development).

## Contents

- [Try it](#try-it)
- [Packages](#packages)
- [JavaScript / TypeScript](#javascript--typescript)
- [Python](#python)
- [Ruby](#ruby)
- [The result](#the-result)
- [Phase calendar](#phase-calendar)
- [How it works](#how-it-works)
- [The maths](#the-maths)
- [Accuracy](#accuracy)
- [Development](#development)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [License](#license)

## Packages

| Language | Package | Install | Source |
| --- | --- | --- | --- |
| JavaScript / TypeScript | `tsukimoji` on npm | `npm install tsukimoji` | [`npm/`](npm/) |
| Python (3.9+) | `tsukimoji` on PyPI | `pip install tsukimoji` | [`python/`](python/) |
| Ruby (2.7+) | `tsukimoji` gem | `gem install tsukimoji` | [`ruby/`](ruby/) |

## JavaScript / TypeScript

```
npm install tsukimoji
```

Works with both CommonJS and ES modules, and ships with TypeScript types.
Requires Node.js 14 or later.

```js
const { getMoonPhase, emoji, name } = require("tsukimoji");
// or: import { getMoonPhase, emoji, name } from "tsukimoji";

const phase = getMoonPhase();
phase.emoji;        // "🌔"
phase.name;         // "Waxing Gibbous"
phase.ageDays;      // 12.3
phase.illumination; // 0.87

emoji();            // "🌔"  (just the emoji, for now)
name();             // "Waxing Gibbous"

getMoonPhase(new Date("2026-01-01T00:00:00Z")); // any specific date

// Moon faces: 🌚 for New Moon and 🌝 for Full Moon
emoji(new Date("2026-10-26T04:00:00Z"), { faces: true }); // "🌝"
```

| Export | Description |
| --- | --- |
| `getMoonPhase(date?, { faces? })` | Full result for `date` (defaults to now). |
| `emoji(date?, { faces? })` | Just the emoji. |
| `name(date?)` | Just the phase name. |
| `calendar(from, to?, { faces? })` | One entry per day; see [Phase calendar](#phase-calendar). |
| `calendarCSV`, `calendarJSON`, `calendarText` | The same days as a CSV, JSON or text string. |
| `calendarICS` | New moons, quarters and full moons as an iCalendar (.ics) file. |
| `PHASES` | The eight `{ emoji, name }` phases, in order. |
| `FACES` | Face emoji used with `faces: true`, by phase index: `{ 0: "🌚", 4: "🌝" }`. |
| `SYNODIC_MONTH_DAYS` | Length of a lunar cycle, `29.530588853`. |
| `KNOWN_NEW_MOON_MS` | Reference new moon, as a Unix timestamp in milliseconds. |

## Python

```
pip install tsukimoji
```

```python
from datetime import datetime, timezone
from tsukimoji import get_moon_phase, emoji, name

phase = get_moon_phase()
phase.emoji          # "🌔"
phase.name           # "Waxing Gibbous"
phase.age_days       # 12.3
phase.illumination   # 0.87
str(phase)           # "🌔"

emoji()              # "🌔"  (just the emoji, for now)
name()               # "Waxing Gibbous"

get_moon_phase(datetime(2026, 1, 1, tzinfo=timezone.utc))  # any specific time

# Moon faces: 🌚 for New Moon and 🌝 for Full Moon
emoji(datetime(2026, 10, 26, 4, tzinfo=timezone.utc), faces=True)  # "🌝"
```

A naive `datetime` (one without a timezone) is treated as UTC. The result is a
frozen `MoonPhase` dataclass.

| Name | Description |
| --- | --- |
| `get_moon_phase(when=None, *, faces=False)` | Full `MoonPhase` for `when` (defaults to now). |
| `emoji(when=None, *, faces=False)` | Just the emoji. |
| `name(when=None)` | Just the phase name. |
| `calendar(start, end=None, *, faces=False)` | List of `CalendarDay`; see [Phase calendar](#phase-calendar). |
| `calendar_csv`, `calendar_json`, `calendar_text` | The same days as a CSV, JSON or text string. |
| `calendar_ics` | New moons, quarters and full moons as an iCalendar (.ics) file. |
| `PHASES` | Tuple of the eight `(emoji, name)` pairs, in order. |
| `FACES` | Face emoji used with `faces=True`, by phase index: `{0: "🌚", 4: "🌝"}`. |
| `SYNODIC_MONTH_DAYS` | Length of a lunar cycle, `29.530588853`. |
| `KNOWN_NEW_MOON` | Reference new moon, as a UTC `datetime`. |

## Ruby

```
gem install tsukimoji
```

Or add it to your `Gemfile`:

```ruby
gem "tsukimoji"
```

```ruby
require "tsukimoji"

phase = Tsukimoji.phase
phase.emoji         # => "🌔"
phase.name          # => "Waxing Gibbous"
phase.age_days      # => 12.3
phase.illumination  # => 0.87
phase.to_s          # => "🌔"

Tsukimoji.emoji     # => "🌔"  (just the emoji, for now)
Tsukimoji.name      # => "Waxing Gibbous"

Tsukimoji.phase(Time.utc(2026, 1, 1)) # any specific time

# Moon faces: 🌚 for New Moon and 🌝 for Full Moon
Tsukimoji.emoji(Time.utc(2026, 10, 26, 4), faces: true) # => "🌝"
```

| Name | Description |
| --- | --- |
| `Tsukimoji.phase(time = Time.now.utc, faces: false)` | Full `Tsukimoji::Phase` for `time`. |
| `Tsukimoji.emoji(time = Time.now.utc, faces: false)` | Just the emoji. |
| `Tsukimoji.name(time = Time.now.utc)` | Just the phase name. |
| `Tsukimoji.calendar(from, to = nil, faces: false)` | Array of `Tsukimoji::CalendarDay`; see [Phase calendar](#phase-calendar). |
| `Tsukimoji.calendar_csv`, `calendar_json`, `calendar_text` | The same days as a CSV, JSON or text string. |
| `Tsukimoji.calendar_ics` | New moons, quarters and full moons as an iCalendar (.ics) file. |
| `Tsukimoji::PHASES` | Array of the eight `{ emoji:, name: }` phases, in order. |
| `Tsukimoji::FACES` | Face emoji used with `faces: true`, by phase index: `{ 0 => "🌚", 4 => "🌝" }`. |
| `Tsukimoji::SYNODIC_MONTH_DAYS` | Length of a lunar cycle, `29.530588853`. |
| `Tsukimoji::KNOWN_NEW_MOON` | Reference new moon, as a UTC `Time`. |

## The result

Every language returns the same four fields. Only the naming style changes
(`ageDays` in JavaScript, `age_days` in Python and Ruby).

| Field | Type | Example | Meaning |
| --- | --- | --- | --- |
| `emoji` | string | `"🌔"` | One of the eight moon-phase emoji. |
| `name` | string | `"Waxing Gibbous"` | English name of the phase. |
| `ageDays` / `age_days` | number | `12.3` | Days since the last new moon (0 to about 29.53). |
| `illumination` | number | `0.87` | Fraction of the moon that is lit (0 = new, 1 = full). |

The eight phases:

| Emoji | Name |
| --- | --- |
| 🌑 | New Moon |
| 🌒 | Waxing Crescent |
| 🌓 | First Quarter |
| 🌔 | Waxing Gibbous |
| 🌕 | Full Moon |
| 🌖 | Waning Gibbous |
| 🌗 | Last Quarter |
| 🌘 | Waning Crescent |

## Phase calendar

`calendar` gives one entry per day for a day, a month, a year, or a range of
any of them. The same call is also available as CSV, JSON, a plain-text
calendar or an iCalendar file.

| You pass | You get |
| --- | --- |
| `"2026-10-04"` | That day |
| `"2026-10-01"`, `"2026-10-15"` | Those days, inclusive |
| `"2026-10"` | That month |
| `"2026-11"`, `"2027-02"` | November through February |
| `"2026"` or `2026` | That year |
| `"2026"`, `"2028"` | 2026 through 2028 |

A range runs from the start of the first value to the end of the second, and
the two can be different sizes (`"2026-10-20"`, `"2027"`). You can also pass a
`Date` (JavaScript), `date`/`datetime` (Python) or `Date`/`Time` (Ruby) for a
single day. All days are UTC.

| | JavaScript | Python | Ruby |
| --- | --- | --- | --- |
| Days | `calendar(from, to?)` | `calendar(start, end=None)` | `Tsukimoji.calendar(from, to = nil)` |
| CSV | `calendarCSV(...)` | `calendar_csv(...)` | `Tsukimoji.calendar_csv(...)` |
| JSON | `calendarJSON(...)` | `calendar_json(...)` | `Tsukimoji.calendar_json(...)` |
| Text | `calendarText(...)` | `calendar_text(...)` | `Tsukimoji.calendar_text(...)` |
| iCalendar | `calendarICS(...)` | `calendar_ics(...)` | `Tsukimoji.calendar_ics(...)` |

All of them take the `faces` option too. The exports are strings, so saving
one is a single call:

```js
fs.writeFileSync("moon-2026.csv", calendarCSV("2026"));
```

```python
Path("moon-2026.json").write_text(calendar_json(2026), encoding="utf-8")
```

```ruby
File.write("moon-2026.txt", Tsukimoji.calendar_text(2026))
```

### How days are chosen

Like a printed moon calendar, each new moon and full moon appears on **one**
day: the day it actually happens. On 2026-10-25, for example, the moon is 99%
lit but still 🌔 Waxing Gibbous, because the full moon itself is on the 26th.

First and last quarter appear on **three** days: the day they happen and the
days either side. The moon changes fastest around the quarters, but still
looks about half lit then (39–61% a day either side), and the quarters get
easier to spot on a calendar.

Only the day of the event gets the exact time (and an iCalendar event). Other
days show the crescent or gibbous phase. `emoji(date)` and the other functions
use the same rule, so they always agree with the calendar.

### Text

`calendarText("2026-10")`:

```
October 2026
   Su    Mo    Tu    We    Th    Fr    Sa
                         1 🌖  2 🌖  3 🌖
 4 🌗  5 🌘  6 🌘  7 🌘  8 🌘  9 🌘 10 🌘
11 🌑 12 🌒 13 🌒 14 🌒 15 🌒 16 🌒 17 🌒
18 🌓 19 🌔 20 🌔 21 🌔 22 🌔 23 🌔 24 🌔
25 🌔 26 🌕 27 🌖 28 🌖 29 🌖 30 🌖 31 🌖

🌗 Last Quarter   2026-10-04 00:02 UTC
🌑 New Moon       2026-10-11 09:13 UTC
🌓 First Quarter  2026-10-18 18:24 UTC
🌕 Full Moon      2026-10-26 03:35 UTC
```

A range covering several months prints one block per month. The text
calendar has two extra options:

| Option | JavaScript | Python / Ruby | Default |
| --- | --- | --- | --- |
| First day of the week, any day name | `weekStart: "monday"` | `week_start="monday"` / `week_start: :monday` | Sunday |
| Day numbers in the grid | `numbers: false` | `numbers=False` / `numbers: false` | shown |

`calendarText("2026-10", { numbers: false })` gives just the emoji:

```
October 2026
Su Mo Tu We Th Fr Sa
            🌖 🌖 🌖
🌗 🌘 🌘 🌘 🌘 🌘 🌘
🌑 🌒 🌒 🌒 🌒 🌒 🌒
🌓 🌔 🌔 🌔 🌔 🌔 🌔
🌔 🌕 🌖 🌖 🌖 🌖 🌖

🌗 Last Quarter   2026-10-04 00:02 UTC
🌑 New Moon       2026-10-11 09:13 UTC
🌓 First Quarter  2026-10-18 18:24 UTC
🌕 Full Moon      2026-10-26 03:35 UTC
```

### CSV and JSON

`calendarCSV("2026-10-03", "2026-10-05")`:

```csv
date,emoji,name,event_time,age_days,illumination
2026-10-03,🌖,Waning Gibbous,,21.65,0.553
2026-10-04,🌗,Last Quarter,2026-10-04T00:02Z,22.65,0.447
2026-10-05,🌘,Waning Crescent,,23.65,0.343
```

`calendarJSON("2026-10-03", "2026-10-05")`:

```json
[
  {"date": "2026-10-03", "emoji": "🌖", "name": "Waning Gibbous", "event_time": null, "age_days": 21.65, "illumination": 0.553},
  {"date": "2026-10-04", "emoji": "🌗", "name": "Last Quarter", "event_time": "2026-10-04T00:02Z", "age_days": 22.65, "illumination": 0.447},
  {"date": "2026-10-05", "emoji": "🌘", "name": "Waning Crescent", "event_time": null, "age_days": 23.65, "illumination": 0.343}
]
```

| Column | Meaning |
| --- | --- |
| `date` | The UTC day, `YYYY-MM-DD`. |
| `emoji`, `name` | The phase for that day, chosen as described above. |
| `event_time` | Exact time of the new moon, quarter or full moon on that day, to the minute. Empty (CSV) or `null` (JSON) on other days. |
| `age_days`, `illumination` | At 12:00 UTC that day, rounded to 2 and 3 decimal places. |

The files are identical whichever language makes them. Column names use
`snake_case` in all three, so a file made in JavaScript reads the same as one
made in Python or Ruby. In memory, the JavaScript fields are `eventTime` and
`ageDays`.

### iCalendar

`calendarICS` turns the new moons, quarters and full moons in a range into an
`.ics` file, with one event at the exact time of each. Import it into Google,
Apple or Outlook Calendar, or host it somewhere and subscribe to it. Your
calendar app shows each event in your own time zone.

To skip the code, subscribe to the ready-made feed (every phase to 2045) from
the [web page](https://samlehman.github.io/tsukimoji/), which has an "Add to
Google Calendar" button, or add
`https://samlehman.github.io/tsukimoji/moon-phases.ics` by URL in any calendar app.

```js
fs.writeFileSync("moon-2027.ics", calendarICS("2027", { faces: true }));
```

```python
Path("moon-2027.ics").write_bytes(calendar_ics(2027, faces=True).encode())
```

```ruby
File.binwrite("moon-2027.ics", Tsukimoji.calendar_ics(2027, faces: true))
```

`calendarICS("2026-10-03", "2026-10-05")`:

```
BEGIN:VCALENDAR
VERSION:2.0
PRODID:-//tsukiMOJi//Moon phases//EN
CALSCALE:GREGORIAN
X-WR-CALNAME:tsukiMOJi moon phases
BEGIN:VEVENT
UID:20261004T000200Z@tsukimoji
DTSTAMP:20261004T000200Z
DTSTART:20261004T000200Z
SUMMARY:🌗 Last Quarter
TRANSP:TRANSPARENT
END:VEVENT
END:VCALENDAR
```

Lines end in CRLF, as the format requires, so write the file as bytes (Python
and Ruby would otherwise change the line endings on Windows). Events take no
time and are marked free, so they never block your calendar. Like the other
exports, the file is identical whichever language makes it.

Event times use the same average lunar cycle as everything else, so they can
be several hours out, and an event close to midnight can land on the
neighbouring day. See [Accuracy](#accuracy).

## How it works

1. Measure how much time has passed since a known new moon (2000-01-06 18:14 UTC).
2. Divide by the average length of a lunar cycle, the synodic month
   (29.530588853 days). The fractional part says how far into the current cycle
   that moment falls, from 0 (new moon) to just under 1.
3. Pick the phase for that moment's UTC day. New moon, first quarter, full moon
   and last quarter are exact moments a quarter cycle apart. New and full moon
   get only the day they happen on; first and last quarter also get the day
   before and the day after. The other days get the crescent or gibbous phase.
   The phase calendar uses the same rule, so the two always agree.
4. Work out illumination from the same fraction with a cosine curve:
   `(1 - cos(2π × fraction)) / 2`.

All three libraries use the same constants and formula, so they give the same
answer for the same moment.

## The maths

The whole calculation is four short formulas.

**1. Days since the reference new moon.** With `t` the moment you ask about and
`ref` = 2000-01-06 18:14 UTC:

```
days = (t − ref) / 86 400 seconds
```

This can be negative for dates before 2000. That's fine.

**2. Age as a fraction of the cycle.** One synodic month (new moon to new moon)
averages `S = 29.530588853` days. Dividing by it counts cycles since the
reference; the whole part is how many full cycles have passed, and the
fractional part is where we are in the current one:

```
cycles = days / S
age    = cycles − floor(cycles)        → always in [0, 1)
ageDays = age × S                      → 0 to about 29.53
```

Using `floor` (not truncation) keeps `age` in `[0, 1)` for negative `days` too.
`age` is effectively the angle between the sun and moon as seen from Earth:
0 is new moon, 0.25 first quarter, 0.5 full moon, 0.75 last quarter.

**3. Phase for the day.** New moon, first quarter, full moon and last quarter
are exact moments, a quarter cycle (`Q = S / 4`, about 7.38 days) apart:

```
event n = ref + n × Q        (n = 0 new, 1 first quarter, 2 full, 3 last quarter, 4 new, …)
```

For the UTC day that starts at `d`, find the last event before the day ends,
and check whether it falls inside the day:

```
n     = ceil((d + 1 day − ref) / Q) − 1
event = ref + n × Q
index = (n mod 4) × 2          if event ≥ d   → 🌑 🌓 🌕 🌗, on the day it happens
        (n mod 4) × 2 + 1      otherwise      → 🌒 🌔 🌖 🌘, the days in between
```

Then, if this day has no event but the day before or the day after has a first
or last quarter, the day takes that quarter (🌓 or 🌗) instead.

So "Full Moon" means the full moon happens that day, not that the moon is
nearly full. The day before is still Waxing Gibbous, even at 99% lit.

**4. Illumination.** Treat the moon as a sphere lit from one side, with the
sun–moon angle `θ = 2π × age`. The lit fraction of the visible disc is:

```
illumination = (1 − cos θ) / 2
```

This is 0 at new moon (cos 0 = 1), 0.5 at the quarters (cos 90° = 0), and 1 at
full moon (cos 180° = −1). It follows a smooth S-curve, so the moon brightens
slowly near new and full and fastest around the quarters.

### Worked example: 2026-01-01 00:00 UTC

```
days          = 9491.2403
cycles        = 9491.2403 / 29.530588853 = 321.4037
age           = 0.4037                    → ageDays = 11.92
n             = ceil((9491.2403 + 1) / 7.3826) − 1 = 1285   → first quarter on 2025-12-27, before this day
index         = (1285 mod 4) × 2 + 1 = 3, no quarter a day either side → 🌔 Waxing Gibbous
illumination  = (1 − cos(2π × 0.4037)) / 2 = 0.911
```

So just under three days before full moon (at 14.77 days), about 91% lit.

## Accuracy

tsukiMOJi uses the *average* length of a lunar cycle. The real moon speeds up
and slows down along its orbit, so actual phase times can differ from this
estimate by more than half a day. That is plenty for showing an emoji, but
if you need exact phase times (for astronomy, tides, or religious calendars),
use a full ephemeris library instead.

The emoji show the moon as seen from the **Northern Hemisphere**. From the
Southern Hemisphere it appears mirrored left to right.

## Development

Each library lives in its own folder and has its own tests, with no extra
dependencies needed to run them.

```sh
# JavaScript
cd npm && npm test

# Python
cd python && python -m unittest discover tests

# Ruby
cd ruby && ruby spec/tsukimoji_spec.rb
```

The Android app has a Kotlin port of the phase and calendar maths in
`android/core`, tested against a calendar made by the JavaScript library.
Run its tests and build the app (needs a JDK 17 or newer and the Android SDK):

```sh
cd android && ./gradlew :core:test :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`bash scripts/check-exports.sh` checks that all three languages still write
byte-identical CSV, JSON, text and iCalendar files.

If you change the algorithm, change it in all three languages and make sure
every test suite still passes, so the libraries keep giving identical results.

## Roadmap

Ideas for future versions, based on what other moon-phase libraries commonly
offer:

- [ ] **Next and previous phases**: dates of the next full moon, new moon, and quarters.
- [x] **Phase calendar**: phases for any day, month or year range, as data, CSV, JSON or text.
- [x] **iCalendar export**: new moons, quarters and full moons as an `.ics` file for any calendar app.
- [ ] **Southern Hemisphere option**: flip waxing and waning emoji.
- [x] **Moon face emoji**: 🌚 and 🌝 for new and full moons, with the `faces` option.
- [ ] **Translated phase names**: starting with Japanese (新月, 満月, and so on).
- [ ] **Command-line tool**: e.g. `npx tsukimoji` printing tonight's moon.
- [ ] **Higher-accuracy mode**: correct for the moon's elliptical orbit.
- [ ] **Moon distance and zodiac sign**: extra fields other libraries often include.
- [ ] **Shared test fixtures**: one set of known dates and phases checked by all three languages.

## Contributing

Issues and pull requests are welcome. For any change that affects results,
please update all three libraries and their tests together.

## License

[MIT](LICENSE)

---

<p align="center">
  <img src="made-in-baltimore.png" alt="Made in Baltimore" width="88" align="middle">
  &nbsp;&nbsp;☕ <a href="https://paypal.me/samlehman">Buy me a coffee</a> · <a href="https://paypal.me/samlehman">こーひーをおごって</a>
</p>
