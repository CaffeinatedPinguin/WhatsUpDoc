import { describe, expect, it } from 'vitest'
import { formatDateTime, formatDuration, formatPercent, formatSince } from './format'

describe('formatting', () => {
  it.each([
    [null, '—'],
    [184, '184 ms'],
    [1200, '1,2 s'],
    [720_000, '12 min'],
    [7_500_000, '2 h 5 min'],
  ])('a duration of %s reads %s', (millis, expected) => {
    expect(formatDuration(millis)).toBe(expected)
  })

  it('availability is never rounded up to 100%', () => {
    expect(formatPercent(0.999999)).toBe('99,99%')
  })

  it.each([
    ['2026-06-10T00:00:00Z', '02:00'],
    ['2026-06-08T00:00:00Z', '08.06, 02:00'],
  ])('since %s reads %s on the tenth', (at, expected) => {
    expect(formatSince(at, '2026-06-10T12:00:00Z', 'Europe/Warsaw')).toBe(expected)
  })

  it('a moment is shown in the given time zone', () => {
    expect(formatDateTime('2026-06-10T00:00:00Z', 'Europe/Warsaw')).toContain('02:00:00')
  })
})
