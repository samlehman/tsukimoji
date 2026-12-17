# frozen_string_literal: true

require "date"
require "time"

# tsukiMOJi ("moon" + "moji", as in emoji) computes the current lunar
# phase for any date and returns the matching emoji, phase name, age in
# days, and illumination fraction.
#
# Ported from the original moon-phase.html JavaScript prototype.
module Tsukimoji
  SYNODIC_MONTH_DAYS = 29.530588853
  SYNODIC_MONTH_SECONDS = SYNODIC_MONTH_DAYS * 24 * 60 * 60

  # A known new moon reference point: 2000-01-06 18:14 UTC.
  KNOWN_NEW_MOON = Time.utc(2000, 1, 6, 18, 14, 0)

  PHASES = [
    { emoji: "\u{1F311}", name: "New Moon" },
    { emoji: "\u{1F312}", name: "Waxing Crescent" },
    { emoji: "\u{1F313}", name: "First Quarter" },
    { emoji: "\u{1F314}", name: "Waxing Gibbous" },
    { emoji: "\u{1F315}", name: "Full Moon" },
    { emoji: "\u{1F316}", name: "Waning Gibbous" },
    { emoji: "\u{1F317}", name: "Last Quarter" },
    { emoji: "\u{1F318}", name: "Waning Crescent" },
  ].freeze

  # Optional face emoji, by phase index: 🌚 for New Moon, 🌝 for Full Moon.
  FACES = { 0 => "\u{1F31A}", 4 => "\u{1F31D}" }.freeze

  # New moon, first quarter, full moon and last quarter are a quarter cycle apart.
  QUARTER_SECONDS = SYNODIC_MONTH_SECONDS / 4

  MONTH_NAMES = %w[January February March April May June July
                   August September October November December].freeze

  DAY_NAMES = %w[sunday monday tuesday wednesday thursday friday saturday].freeze

  # Immutable result of a phase calculation.
  Phase = Struct.new(:emoji, :name, :age_days, :illumination, keyword_init: true) do
    def to_s
      emoji
    end
  end

  # One day of a phase calendar. event_time is set on the day of an exact
  # new moon, quarter or full moon, and nil otherwise.
  CalendarDay = Struct.new(:date, :emoji, :name, :event_time, :age_days, :illumination,
                           keyword_init: true)

  class << self
    # Returns a Tsukimoji::Phase for the given time (defaults to now, UTC).
    # Pass faces: true to get 🌚 and 🌝 for new and full moons.
    #
    # The phase is the one for the time's UTC day, the same as calendar: new
    # and full moon only on the day they happen, first and last quarter on
    # that day and the days either side, crescent or gibbous in between.
    # age_days and illumination are for the exact moment.
    def phase(time = Time.now.utc, faces: false)
      time = time.utc
      elapsed_seconds = time.to_f - KNOWN_NEW_MOON.to_f
      cycles = elapsed_seconds / SYNODIC_MONTH_SECONDS
      age = ((cycles % 1) + 1) % 1
      index, = day_phase(Time.utc(time.year, time.month, time.day))
      illumination = (1 - Math.cos(age * 2 * Math::PI)) / 2

      data = PHASES[index]
      Phase.new(
        emoji: (faces && FACES[index]) || data[:emoji],
        name: data[:name],
        age_days: age * SYNODIC_MONTH_DAYS,
        illumination: illumination
      )
    end

    # Convenience shortcut: just the emoji for the given time.
    def emoji(time = Time.now.utc, faces: false)
      phase(time, faces: faces).emoji
    end

    # Convenience shortcut: just the phase name for the given time.
    def name(time = Time.now.utc)
      phase(time).name
    end

    # One Tsukimoji::CalendarDay per UTC day from the start of +from+ to the
    # end of +to+ (or just +from+). Each is a year ("2026" or 2026), a month
    # ("2026-10"), a day ("2026-10-04"), a Date or a Time.
    #
    # New moon, first quarter, full moon and last quarter are named on the day
    # they happen, with event_time set. First and last quarter also cover the
    # day before and the day after (without an event time). Other days get the
    # crescent or gibbous phase. age_days and illumination are at 12:00 UTC.
    def calendar(from, to = nil, faces: false)
      first = span(from).first
      last = span(to.nil? ? from : to).last
      raise ArgumentError, "to is before from" if last < first

      (first..last).map do |day|
        day_start = Time.utc(day.year, day.month, day.day)
        index, event = day_phase(day_start)
        noon = phase(day_start + 43_200)
        CalendarDay.new(
          date: day,
          emoji: (faces && FACES[index]) || PHASES[index][:emoji],
          name: PHASES[index][:name],
          event_time: event,
          age_days: noon.age_days,
          illumination: noon.illumination
        )
      end
    end

    # The calendar as CSV, one row per day, with a header row.
    def calendar_csv(from, to = nil, faces: false)
      lines = ["date,emoji,name,event_time,age_days,illumination"]
      calendar(from, to, faces: faces).each do |d|
        event = d.event_time ? minute_iso(d.event_time) : ""
        lines << [d.date.iso8601, d.emoji, d.name, event,
                  format("%.2f", d.age_days), format("%.3f", d.illumination)].join(",")
      end
      "#{lines.join("
")}
"
    end

    # The calendar as a JSON array, one object per day.
    def calendar_json(from, to = nil, faces: false)
      rows = calendar(from, to, faces: faces).map do |d|
        event = d.event_time ? "\"#{minute_iso(d.event_time)}\"" : "null"
        %(  {"date": "#{d.date.iso8601}", "emoji": "#{d.emoji}", "name": "#{d.name}", ) +
          %("event_time": #{event}, ) +
          %("age_days": #{format("%.2f", d.age_days)}, "illumination": #{format("%.3f", d.illumination)}})
      end
      "[
#{rows.join(",
")}
]
"
    end

    # The calendar as plain text: a grid per month, followed by that month's
    # exact new moon, quarter and full moon times. Weeks start on Sunday; pass
    # week_start: :monday (or any day name) to change that, and
    # numbers: false for a grid of just the emoji, without day numbers.
    def calendar_text(from, to = nil, faces: false, numbers: true, week_start: :sunday)
      first_day = DAY_NAMES.index(week_start.to_s.downcase)
      raise ArgumentError, "week_start must be a day name, got #{week_start}" if first_day.nil?

      headings = Array.new(7) { |i| DAY_NAMES[(first_day + i) % 7][0, 2].capitalize }
      months = calendar(from, to, faces: faces).group_by { |d| [d.date.year, d.date.month] }

      blocks = months.map do |(year, month), days|
        length = Date.new(year, month, -1).day
        offset = (Date.new(year, month, 1).wday - first_day) % 7
        cells = Array.new(offset + length)
        days.each { |d| cells[offset + d.date.day - 1] = d }

        header = headings.map { |h| numbers ? "   #{h}" : h }.join(" ")
        lines = ["#{MONTH_NAMES[month - 1]} #{year}", header]
        cells.each_slice(7) do |week|
          week.pop until week.empty? || week.last
          next if week.empty?

          lines << week.map { |d| text_cell(d, numbers) }.join(" ")
        end
        events = days.select(&:event_time)
        unless events.empty?
          lines << ""
          events.each do |d|
            t = minute_iso(d.event_time)
            lines << "#{d.emoji} #{d.name.ljust(13)}  #{t[0, 10]} #{t[11, 5]} UTC"
          end
        end
        lines.join("
")
      end
      "#{blocks.join("

")}
"
    end

    # The calendar's new moons, quarters and full moons as an iCalendar (.ics)
    # file, one event at the exact time of each, to import into or subscribe
    # to from Google, Apple or Outlook Calendar. Lines end in CRLF, as the
    # format requires, so write it with File.binwrite.
    def calendar_ics(from, to = nil, faces: false)
      lines = ["BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//tsukiMOJi//Moon phases//EN",
               "CALSCALE:GREGORIAN", "X-WR-CALNAME:tsukiMOJi moon phases"]
      calendar(from, to, faces: faces).each do |d|
        next unless d.event_time

        t = minute_ics(d.event_time)
        lines.push("BEGIN:VEVENT", "UID:#{t}@tsukimoji", "DTSTAMP:#{t}", "DTSTART:#{t}",
                   "SUMMARY:#{d.emoji} #{d.name}", "TRANSP:TRANSPARENT", "END:VEVENT")
      end
      lines << "END:VCALENDAR"
      "#{lines.join("\r\n")}\r\n"
    end

    private

    # The phase of the UTC day starting at +day_start+: [phase index, event time or nil].
    def day_phase(day_start)
      index, event = principal_day(day_start)
      return [index, event] if event

      # First and last quarter also cover the day before and the day after.
      [day_start - 86_400, day_start + 86_400].each do |near|
        i, e = principal_day(near)
        return [i, nil] if e && i % 4 == 2
      end
      [index, nil]
    end

    def principal_day(day_start)
      # The last principal phase before the end of this day.
      n = ((day_start.to_f + 86_400 - KNOWN_NEW_MOON.to_f) / QUARTER_SECONDS).ceil - 1
      event = KNOWN_NEW_MOON + (n * QUARTER_SECONDS)
      is_event = event >= day_start
      [((n % 4) * 2) + (is_event ? 0 : 1), is_event ? event : nil]
    end

    # "2026", "2026-10", "2026-10-04", 2026, a Date or a Time -> [first day, last day].
    def span(value)
      case value
      when Time then return [value.getutc.to_date] * 2
      when DateTime then return [value.new_offset(0).to_date] * 2
      when Date then return [value, value]
      end

      m = /\A(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?\z/.match(value.to_s) if value.is_a?(String) || value.is_a?(Integer)
      year = m ? m[1].to_i : 0
      month = m && m[2] ? m[2].to_i : 1
      raise ArgumentError, "Expected YYYY, YYYY-MM or YYYY-MM-DD, got #{value}" if !m || year < 1 || !month.between?(1, 12)

      if m[3]
        raise ArgumentError, "No such date: #{value}" unless Date.valid_date?(year, month, m[3].to_i)

        return [Date.new(year, month, m[3].to_i)] * 2
      end
      return [Date.new(year, month, 1), Date.new(year, month, -1)] if m[2]

      [Date.new(year, 1, 1), Date.new(year, 12, 31)]
    end

    def text_cell(day, numbers)
      return numbers ? "     " : "  " if day.nil?

      numbers ? "#{day.date.day.to_s.rjust(2)} #{day.emoji}" : day.emoji
    end

    # "2026-10-04T00:02Z": event times are only accurate to minutes at best.
    def minute_iso(time)
      time.utc.strftime("%Y-%m-%dT%H:%MZ")
    end

    # "20261004T000200Z": iCalendar's UTC date-time form, to the minute like the other exports.
    def minute_ics(time)
      time.utc.strftime("%Y%m%dT%H%M00Z")
    end
  end
end
