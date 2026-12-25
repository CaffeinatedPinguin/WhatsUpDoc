import { formatDateTime, formatSince } from '../../shared/ui'
import { CheckStatus, HistoryRange } from './model'
import type { Check, StatusView } from './model'

/** One block of the page: a group of local checks, or a group of one remote instance. */
export interface Section {
  readonly key: string
  readonly title: string
  readonly note: string | null
  readonly checks: readonly Check[]
}

const LOCAL_SOURCE = 'local'

/** Worst first: the order of the headline. */
const SEVERITY: readonly CheckStatus[] = [
  CheckStatus.DOWN,
  CheckStatus.WARN,
  CheckStatus.UNKNOWN,
  CheckStatus.MAINTENANCE,
  CheckStatus.UP,
]

function groupsOf(
  checks: readonly Check[],
  describe: (group: string) => Omit<Section, 'checks'>,
): Section[] {
  const groups = [...new Set(checks.map((check) => check.group))]
  return groups.map((group) => ({
    ...describe(group),
    checks: checks.filter((check) => check.group === group),
  }))
}

function sourceNote(view: StatusView, lastSeenAt: string | null, stale: boolean): string {
  if (lastSeenAt === null) {
    return 'Nie otrzymano jeszcze żadnych danych'
  }
  const when = formatDateTime(lastSeenAt, view.zone)
  return stale ? `Brak świeżych danych, ostatnio ${when}` : `instancja zdalna, dane z ${when}`
}

export function sectionsOf(view: StatusView): Section[] {
  const local = view.checks.filter((check) => check.source === LOCAL_SOURCE)
  const sections = groupsOf(local, (group) => ({ key: group, title: group, note: null }))
  for (const source of view.sources) {
    const note = sourceNote(view, source.lastSeenAt, source.stale)
    const own = view.checks.filter((check) => check.source === source.id)
    if (own.length === 0) {
      sections.push({ key: source.id, title: source.name, note, checks: [] })
      continue
    }
    sections.push(
      ...groupsOf(own, (group) => ({
        key: `${source.id}/${group}`,
        title: `${source.name} · ${group}`,
        note,
      })),
    )
  }
  return sections
}

export interface Tally {
  readonly status: CheckStatus
  readonly count: number
}

/** How many checks are in each status that occurs, worst first. */
export function tallyOf(checks: readonly Check[]): Tally[] {
  return SEVERITY.map((status) => ({
    status,
    count: checks.filter((check) => check.status === status).length,
  })).filter((tally) => tally.count > 0)
}

const plural = new Intl.PluralRules('pl-PL')

/** Polish has three forms: 1 rzecz, 2 rzeczy, 5 rzeczy. */
interface Forms {
  readonly one: string
  readonly few: string
  readonly many: string
}

function counted(count: number, forms: Forms): string {
  const rule = plural.select(count)
  const form = rule === 'one' || rule === 'few' ? forms[rule] : forms.many
  return `${String(count)} ${form}`
}

const PHRASE: Record<CheckStatus, Forms> = {
  [CheckStatus.DOWN]: {
    one: 'rzecz nie działa',
    few: 'rzeczy nie działają',
    many: 'rzeczy nie działa',
  },
  [CheckStatus.WARN]: { one: 'ostrzeżenie', few: 'ostrzeżenia', many: 'ostrzeżeń' },
  [CheckStatus.UNKNOWN]: { one: 'bez danych', few: 'bez danych', many: 'bez danych' },
  [CheckStatus.MAINTENANCE]: { one: 'w pracach', few: 'w pracach', many: 'w pracach' },
  [CheckStatus.UP]: { one: 'działa', few: 'działają', many: 'działa' },
}

/** States that would read as good news. */
const CALM: readonly CheckStatus[] = [CheckStatus.UP, CheckStatus.MAINTENANCE]

export interface Headline {
  readonly status: CheckStatus
  readonly title: string
  readonly details: string
}

function titleOf(tally: readonly Tally[]): string {
  const worst = tally[0]
  if (worst === undefined) {
    return 'Nie skonfigurowano żadnych sprawdzeń'
  }
  if (worst.status === CheckStatus.UP) {
    return 'Wszystko działa'
  }
  if (worst.status === CheckStatus.MAINTENANCE) {
    return tally.length === 1 ? 'Prace techniczne' : 'Wszystko działa, część w pracach'
  }
  return counted(worst.count, PHRASE[worst.status])
}

/** A short time today, with the day when it was earlier. */
function sinceOf(view: StatusView, check: Check): string {
  if (check.since === null) {
    return check.name
  }
  return `${check.name} od ${formatSince(check.since, view.generatedAt, view.zone)}`
}

/** The banner: what is wrong and since when, then the rest in a few words. */
export function headlineOf(view: StatusView): Headline {
  const tally = tallyOf(view.checks)
  const worst = tally[0]?.status
  const silent = view.sources.filter((source) => source.stale).map((source) => source.name)
  // A silent instance that never sent a check would otherwise leave "all up" on the page.
  const unheard = silent.length > 0 && (worst === undefined || CALM.includes(worst))
  const failing = view.checks
    .filter((check) => check.status === CheckStatus.DOWN)
    .map((check) => sinceOf(view, check))
  const others = tally
    .slice(1)
    .filter(({ status }) => status !== CheckStatus.UP)
    .map(({ status, count }) => counted(count, PHRASE[status]))
  const silence = silent.length === 0 ? '' : `Brak danych od: ${silent.join(', ')}`
  const details = [
    failing.join('; '),
    others.join(', '),
    unheard ? '' : silence,
    `Aktualizacja ${formatDateTime(view.generatedAt, view.zone)}`,
  ]
  return {
    status: unheard ? CheckStatus.UNKNOWN : (worst ?? CheckStatus.UNKNOWN),
    title: unheard ? silence : titleOf(tally),
    details: details.filter((part) => part !== '').join('. '),
  }
}

/** Ranges short enough to name the time of a bar, not only its day. */
export const TIMED_RANGES: readonly HistoryRange[] = [HistoryRange.DAY, HistoryRange.WEEK]

export function averageOf(times: readonly (number | null)[]): number | null {
  const known = times.filter((time) => time !== null)
  if (known.length === 0) {
    return null
  }
  return Math.round(known.reduce((sum, time) => sum + time, 0) / known.length)
}
