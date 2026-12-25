import { describe, expect, it } from 'vitest'
import example from '../../../../api/status.example.json'
import { statusViewSchema } from './model'
import { averageOf, headlineOf, sectionsOf, tallyOf } from './view'

// The backend test asserts that the server returns this very file.
const view = statusViewSchema.parse(example)

describe('sections', () => {
  it('local checks are grouped first, then every remote instance', () => {
    const titles = sectionsOf(view).map((section) => section.title)

    expect(titles).toEqual(['Strony', 'Dom', 'Biuro · Biuro'])
  })

  it('a silent instance says when it was last heard', () => {
    const silent = {
      ...view,
      sources: [{ id: 'office', name: 'Biuro', lastSeenAt: null, stale: true }],
      checks: [],
    }

    expect(sectionsOf(silent)).toEqual([
      { key: 'office', title: 'Biuro', note: 'Nie otrzymano jeszcze żadnych danych', checks: [] },
    ])
  })
})

describe('summary', () => {
  it('counts the statuses that occur, worst first', () => {
    expect(tallyOf(view.checks)).toEqual([
      { status: 'DOWN', count: 1 },
      { status: 'UNKNOWN', count: 2 },
      { status: 'UP', count: 2 },
    ])
  })

  it('the headline names what is down and since when', () => {
    const headline = headlineOf(view)

    expect(headline.title).toBe('1 rzecz nie działa')
    expect(headline.details).toContain('NAS od 02:00. 2 bez danych')
  })

  it.each([
    [2, '2 rzeczy nie działają'],
    [5, '5 rzeczy nie działa'],
  ])('%s failures are counted in Polish', (count, title) => {
    const failing = view.checks.filter((check) => check.status === 'DOWN')
    const many = Array.from({ length: count }, () => failing).flat()

    expect(headlineOf({ ...view, checks: many }).title).toBe(title)
  })

  it('a silent instance without checks is not good news', () => {
    const quiet = {
      ...view,
      sources: [{ id: 'office', name: 'Biuro', lastSeenAt: null, stale: true }],
      checks: view.checks.filter((check) => check.status === 'UP'),
    }

    const headline = headlineOf(quiet)

    expect(headline).toMatchObject({ status: 'UNKNOWN', title: 'Brak danych od: Biuro' })
  })

  it('a page paused as a whole says that works are under way', () => {
    const paused = view.checks.map((check) => ({ ...check, status: 'MAINTENANCE' as const }))

    expect(headlineOf({ ...view, checks: paused }).title).toBe('Prace techniczne')
  })
})

describe('response times', () => {
  it('the average skips results without a time', () => {
    expect(averageOf([100, null, 201])).toBe(151)
    expect(averageOf([null])).toBeNull()
  })
})
