# frozen_string_literal: true

require_relative "../lib/tsukimoji"

failures = []

def check(failures, label, condition)
  if condition
    puts "PASS: #{label}"
  else
    failures << label
    puts "FAIL: #{label}"
  end
end

# Known new moon instant itself should report ~New Moon, ~0% illumination.
at_new_moon = Tsukimoji.phase(Time.utc(2000, 1, 6, 18, 14, 0))
check(failures, "new moon emoji", at_new_moon.emoji == "\u{1F311}")
check(failures, "new moon name", at_new_moon.name == "New Moon")
check(failures, "new moon illumination near 0", at_new_moon.illumination < 0.01)

# Half a synodic month later should land on (or very near) Full Moon.
half_cycle_later = Time.utc(2000, 1, 6, 18, 14, 0) + (Tsukimoji::SYNODIC_MONTH_SECONDS / 2)
at_full_moon = Tsukimoji.phase(half_cycle_later)
check(failures, "full moon emoji", at_full_moon.emoji == "\u{1F315}")
check(failures, "full moon illumination near 1", at_full_moon.illumination > 0.99)

# phase() always returns one of the eight known emoji.
sample = Tsukimoji.phase(Time.utc(2026, 10, 1, 12, 0, 0))
check(failures, "sample is a known phase",
      Tsukimoji::PHASES.map { |p| p[:emoji] }.include?(sample.emoji))
check(failures, "age_days in range", sample.age_days >= 0 && sample.age_days < 29.6)

# emoji()/name() shortcuts match phase()
check(failures, "emoji shortcut matches",
      Tsukimoji.emoji(half_cycle_later) == at_full_moon.emoji)
check(failures, "name shortcut matches",
      Tsukimoji.name(half_cycle_later) == at_full_moon.name)

# Moment at a given fraction of a cycle, some whole cycles from the reference.
def at_cycle(cycles)
  Tsukimoji::KNOWN_NEW_MOON + (cycles * Tsukimoji::SYNODIC_MONTH_SECONDS)
end

# Every phase at its exact point, in this cycle, before 2000 and well after.
[0, -3, 120].each do |cycle|
  Tsukimoji::PHASES.each_with_index do |expected, k|
    phase = Tsukimoji.phase(at_cycle(cycle + (k / 8.0)))
    check(failures, "cycle #{cycle}: #{expected[:name]} at #{k}/8",
          phase.emoji == expected[:emoji] && phase.name == expected[:name])
  end
end

# Day rule: full moon (2026-11-24 16:19 UTC) only on its UTC day.
check(failures, "day rule: day before full moon is gibbous",
      Tsukimoji.phase(Time.utc(2026, 11, 23, 23, 0)).name == "Waxing Gibbous")
check(failures, "day rule: full moon from the start of its day",
      Tsukimoji.phase(Time.utc(2026, 11, 24, 0, 30)).name == "Full Moon")
check(failures, "day rule: full moon to the end of its day",
      Tsukimoji.phase(Time.utc(2026, 11, 24, 23, 30)).name == "Full Moon")
check(failures, "day rule: day after full moon is waning",
      Tsukimoji.phase(Time.utc(2026, 11, 25, 0, 30)).name == "Waning Gibbous")
check(failures, "day rule: uses the UTC day",
      Tsukimoji.phase(Time.new(2026, 11, 24, 20, 0, 0, "-05:00")).name == "Waning Gibbous")
check(failures, "day rule: matches the calendar every hour",
      Tsukimoji.calendar("2026").all? do |d|
        (0...24).all? { |h| Tsukimoji.phase(Time.utc(d.date.year, d.date.month, d.date.day, h, 30)).name == d.name }
      end)

# Face emoji option: 🌚 and 🌝 replace new and full moon, nothing else changes.
check(failures, "faces: new moon is 🌚", Tsukimoji.phase(Tsukimoji::KNOWN_NEW_MOON, faces: true).emoji == "\u{1F31A}")
check(failures, "faces: full moon is 🌝", Tsukimoji.phase(half_cycle_later, faces: true).emoji == "\u{1F31D}")
check(failures, "faces: names unchanged", Tsukimoji.phase(half_cycle_later, faces: true).name == "Full Moon")
check(failures, "faces: off by default", Tsukimoji.phase(Tsukimoji::KNOWN_NEW_MOON).emoji == "\u{1F311}")
check(failures, "faces: emoji shortcut", Tsukimoji.emoji(half_cycle_later, faces: true) == "\u{1F31D}")
Tsukimoji::PHASES.each_with_index do |expected, k|
  want = Tsukimoji::FACES.fetch(k, expected[:emoji])
  check(failures, "faces: #{expected[:name]} at #{k}/8",
        Tsukimoji.phase(at_cycle(k / 8.0), faces: true).emoji == want)
end

# Quarters are half lit.
check(failures, "first quarter ~50% lit", (Tsukimoji.phase(at_cycle(2 / 8.0)).illumination - 0.5).abs < 0.001)
check(failures, "last quarter ~50% lit", (Tsukimoji.phase(at_cycle(6 / 8.0)).illumination - 0.5).abs < 0.001)

# Phase calendar: ranges.
check(failures, "calendar: month", Tsukimoji.calendar("2026-10").size == 31)
check(failures, "calendar: year", Tsukimoji.calendar("2026").size == 365)
check(failures, "calendar: year as integer", Tsukimoji.calendar(2026).size == 365)
check(failures, "calendar: year range", Tsukimoji.calendar("2027", "2028").size == 731)
check(failures, "calendar: day range", Tsukimoji.calendar("2026-10-03", "2026-10-05").size == 3)
winter = Tsukimoji.calendar("2026-11", "2027-02")
check(failures, "calendar: month range", winter.size == 120)
check(failures, "calendar: first and last day",
      winter.first.date == Date.new(2026, 11, 1) && winter.last.date == Date.new(2027, 2, 28))
check(failures, "calendar: Date input", Tsukimoji.calendar(Date.new(2026, 10, 4)).first.date == Date.new(2026, 10, 4))
check(failures, "calendar: Time uses its UTC day",
      Tsukimoji.calendar(Time.utc(2026, 10, 4, 23)).first.date == Date.new(2026, 10, 4))
["2026-13", "2026-02-30", "26", "2026-1", 0].each do |bad|
  threw = begin
    Tsukimoji.calendar(bad)
    false
  rescue ArgumentError
    true
  end
  check(failures, "calendar: rejects #{bad.inspect}", threw)
end
reversed = begin
  Tsukimoji.calendar("2027", "2026")
  false
rescue ArgumentError
  true
end
check(failures, "calendar: rejects reversed range", reversed)

# Phase calendar: each principal phase's exact time is on the day it happens.
october = Tsukimoji.calendar("2026-10")
check(failures, "calendar: October 2026 events",
      october.select(&:event_time).map { |d| "#{d.date} #{d.name}" } ==
        ["2026-10-04 Last Quarter", "2026-10-11 New Moon", "2026-10-18 First Quarter", "2026-10-26 Full Moon"])
check(failures, "calendar: day before full moon is gibbous", october[24].name == "Waxing Gibbous")
principal = ["New Moon", "First Quarter", "Full Moon", "Last Quarter"]
names = Tsukimoji::PHASES.map { |p| p[:name] }
decades = Tsukimoji.calendar("1999", "2031")
# New and full moons only on the day they happen; quarters on that day and the days either side.
check(failures, "calendar: principal phases on event days, quarters a day either side",
      decades.each_cons(3).all? do |prev, d, nxt|
        near = !d.event_time && [prev, nxt].find { |n| n.event_time && n.name.end_with?("Quarter") }
        principal.include?(d.name) == !!(d.event_time || near) && (!near || d.name == near.name)
      end)
check(failures, "calendar: event time is on its own day",
      decades.all? { |d| d.event_time.nil? || d.event_time.utc.to_date == d.date })
check(failures, "calendar: phases follow in order",
      decades.each_cons(2).all? { |a, b| [0, 1].include?((names.index(b.name) - names.index(a.name)) % 8) })
faces_october = Tsukimoji.calendar("2026-10", faces: true)
check(failures, "calendar: faces",
      faces_october[10].emoji == "\u{1F31A}" && faces_october[25].emoji == "\u{1F31D}" &&
        faces_october[24].emoji == "\u{1F314}")

# Phase calendar: exports. These exact strings are shared by all three languages.
check(failures, "calendar: CSV", Tsukimoji.calendar_csv("2026-10-03", "2026-10-05") ==
  "date,emoji,name,event_time,age_days,illumination\n" \
  "2026-10-03,🌗,Last Quarter,,21.65,0.553\n" \
  "2026-10-04,🌗,Last Quarter,2026-10-04T00:02Z,22.65,0.447\n" \
  "2026-10-05,🌗,Last Quarter,,23.65,0.343\n")
check(failures, "calendar: JSON", Tsukimoji.calendar_json("2026-10-03", "2026-10-05") ==
  "[\n" \
  '  {"date": "2026-10-03", "emoji": "🌗", "name": "Last Quarter", "event_time": null, "age_days": 21.65, "illumination": 0.553},' "\n" \
  '  {"date": "2026-10-04", "emoji": "🌗", "name": "Last Quarter", "event_time": "2026-10-04T00:02Z", "age_days": 22.65, "illumination": 0.447},' "\n" \
  '  {"date": "2026-10-05", "emoji": "🌗", "name": "Last Quarter", "event_time": null, "age_days": 23.65, "illumination": 0.343}' "\n" \
  "]\n")
check(failures, "calendar: iCal", Tsukimoji.calendar_ics("2026-10-03", "2026-10-05") ==
  "BEGIN:VCALENDAR\r\n" \
  "VERSION:2.0\r\n" \
  "PRODID:-//tsukiMOJi//Moon phases//EN\r\n" \
  "CALSCALE:GREGORIAN\r\n" \
  "X-WR-CALNAME:tsukiMOJi moon phases\r\n" \
  "BEGIN:VEVENT\r\n" \
  "UID:20261004T000200Z@tsukimoji\r\n" \
  "DTSTAMP:20261004T000200Z\r\n" \
  "DTSTART:20261004T000200Z\r\n" \
  "SUMMARY:🌗 Last Quarter\r\n" \
  "TRANSP:TRANSPARENT\r\n" \
  "END:VEVENT\r\n" \
  "END:VCALENDAR\r\n")
check(failures, "calendar: iCal has one event per principal phase",
      Tsukimoji.calendar_ics("2026-10").scan("BEGIN:VEVENT").size == 4)
check(failures, "calendar: iCal full moon face",
      Tsukimoji.calendar_ics("2026-10-26", faces: true).include?("SUMMARY:\u{1F31D} Full Moon\r\n"))
check(failures, "calendar: iCal with no events", Tsukimoji.calendar_ics("2026-10-05") ==
  "BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//tsukiMOJi//Moon phases//EN\r\nCALSCALE:GREGORIAN\r\nX-WR-CALNAME:tsukiMOJi moon phases\r\nEND:VCALENDAR\r\n")
require "json"
check(failures, "calendar: JSON parses", JSON.parse(Tsukimoji.calendar_json("2026")).size == 365)
check(failures, "calendar: text, weeks from Monday", Tsukimoji.calendar_text("2026-10", week_start: :monday) ==
  "October 2026\n" \
  "   Mo    Tu    We    Th    Fr    Sa    Su\n" \
  "                   1 🌖  2 🌖  3 🌗  4 🌗\n" \
  " 5 🌗  6 🌘  7 🌘  8 🌘  9 🌘 10 🌘 11 🌑\n" \
  "12 🌒 13 🌒 14 🌒 15 🌒 16 🌒 17 🌓 18 🌓\n" \
  "19 🌓 20 🌔 21 🌔 22 🌔 23 🌔 24 🌔 25 🌔\n" \
  "26 🌕 27 🌖 28 🌖 29 🌖 30 🌖 31 🌖\n" \
  "\n" \
  "🌗 Last Quarter   2026-10-04 00:02 UTC\n" \
  "🌑 New Moon       2026-10-11 09:13 UTC\n" \
  "🌓 First Quarter  2026-10-18 18:24 UTC\n" \
  "🌕 Full Moon      2026-10-26 03:35 UTC\n")
check(failures, "calendar: text spans months, from Monday",
      Tsukimoji.calendar_text("2026-10-30", "2026-11-02", week_start: :monday) ==
  "October 2026\n" \
  "   Mo    Tu    We    Th    Fr    Sa    Su\n" \
  "                        30 🌖 31 🌖\n" \
  "\n" \
  "November 2026\n" \
  "   Mo    Tu    We    Th    Fr    Sa    Su\n" \
  "                                     1 🌗\n" \
  " 2 🌗\n" \
  "\n" \
  "🌗 Last Quarter   2026-11-02 12:46 UTC\n")

check(failures, "calendar: text, weeks from Sunday by default", Tsukimoji.calendar_text("2026-10") ==
  "October 2026\n" \
  "   Su    Mo    Tu    We    Th    Fr    Sa\n" \
  "                         1 🌖  2 🌖  3 🌗\n" \
  " 4 🌗  5 🌗  6 🌘  7 🌘  8 🌘  9 🌘 10 🌘\n" \
  "11 🌑 12 🌒 13 🌒 14 🌒 15 🌒 16 🌒 17 🌓\n" \
  "18 🌓 19 🌓 20 🌔 21 🌔 22 🌔 23 🌔 24 🌔\n" \
  "25 🌔 26 🌕 27 🌖 28 🌖 29 🌖 30 🌖 31 🌖\n" \
  "\n" \
  "🌗 Last Quarter   2026-10-04 00:02 UTC\n" \
  "🌑 New Moon       2026-10-11 09:13 UTC\n" \
  "🌓 First Quarter  2026-10-18 18:24 UTC\n" \
  "🌕 Full Moon      2026-10-26 03:35 UTC\n")
check(failures, "calendar: text spans months", Tsukimoji.calendar_text("2026-10-30", "2026-11-02") ==
  "October 2026\n" \
  "   Su    Mo    Tu    We    Th    Fr    Sa\n" \
  "                              30 🌖 31 🌖\n" \
  "\n" \
  "November 2026\n" \
  "   Su    Mo    Tu    We    Th    Fr    Sa\n" \
  " 1 🌗  2 🌗\n" \
  "\n" \
  "🌗 Last Quarter   2026-11-02 12:46 UTC\n")
check(failures, "calendar: text without numbers", Tsukimoji.calendar_text("2026-10", numbers: false) ==
  "October 2026\n" \
  "Su Mo Tu We Th Fr Sa\n" \
  "            🌖 🌖 🌗\n" \
  "🌗 🌗 🌘 🌘 🌘 🌘 🌘\n" \
  "🌑 🌒 🌒 🌒 🌒 🌒 🌓\n" \
  "🌓 🌓 🌔 🌔 🌔 🌔 🌔\n" \
  "🌔 🌕 🌖 🌖 🌖 🌖 🌖\n" \
  "\n" \
  "🌗 Last Quarter   2026-10-04 00:02 UTC\n" \
  "🌑 New Moon       2026-10-11 09:13 UTC\n" \
  "🌓 First Quarter  2026-10-18 18:24 UTC\n" \
  "🌕 Full Moon      2026-10-26 03:35 UTC\n")
bad_week_start = begin
  Tsukimoji.calendar_text("2026", week_start: :funday)
  false
rescue ArgumentError
  true
end
check(failures, "calendar: rejects bad week_start", bad_week_start)

if failures.empty?
  puts "\nAll checks passed."
  exit 0
else
  puts "\n#{failures.size} check(s) failed: #{failures.join(', ')}"
  exit 1
end
