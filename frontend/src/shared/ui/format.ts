const LOCALE = 'pl-PL'

const MILLIS_PER_SECOND = 1000

const SECONDS_PER_MINUTE = 60

const MINUTES_PER_HOUR = 60

const NOTHING = '—'

const seconds = new Intl.NumberFormat(LOCALE, { maximumFractionDigits: 1 })

const percent = new Intl.NumberFormat(LOCALE, {
  style: 'percent',
  maximumFractionDigits: 2,
  // Never rounds up: 99,999% of the time is not 100%.
  roundingMode: 'floor',
})

/** "184 ms", "1,2 s", "12 min" or "2 h 5 min". */
export function formatDuration(millis: number | null): string {
  if (millis === null) {
    return NOTHING
  }
  if (millis < MILLIS_PER_SECOND) {
    return `${String(millis)} ms`
  }
  const total = millis / MILLIS_PER_SECOND
  if (total < SECONDS_PER_MINUTE) {
    return `${seconds.format(total)} s`
  }
  const minutes = Math.floor(total / SECONDS_PER_MINUTE)
  if (minutes < MINUTES_PER_HOUR) {
    return `${String(minutes)} min`
  }
  const hours = Math.floor(minutes / MINUTES_PER_HOUR)
  return `${String(hours)} h ${String(minutes % MINUTES_PER_HOUR)} min`
}

export function formatPercent(ratio: number | null): string {
  return ratio === null ? NOTHING : percent.format(ratio)
}

/** A moment in the time zone of the configuration. */
export function formatDateTime(at: string | null, zone: string): string {
  if (at === null) {
    return NOTHING
  }
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: zone,
    day: '2-digit',
    month: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).format(new Date(at))
}

/** A day of the month and a time, such as "10.06, 02:00". */
export function formatMoment(at: string, zone: string): string {
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: zone,
    day: '2-digit',
    month: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(at))
}

/** Only the time for a moment of the same day as `now`. */
export function formatSince(at: string, now: string, zone: string): string {
  if (formatDate(at, zone) !== formatDate(now, zone)) {
    return formatMoment(at, zone)
  }
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: zone,
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(at))
}

export function formatDate(at: string, zone: string): string {
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: zone,
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(at))
}
