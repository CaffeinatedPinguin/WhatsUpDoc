import { z } from 'zod'

// Zod otherwise probes for eval, which the Content-Security-Policy of the page reports as a violation.
z.config({ jitless: true })

export const CheckStatus = {
  UP: 'UP',
  WARN: 'WARN',
  DOWN: 'DOWN',
  UNKNOWN: 'UNKNOWN',
  MAINTENANCE: 'MAINTENANCE',
} as const
export type CheckStatus = (typeof CheckStatus)[keyof typeof CheckStatus]

export const CheckKind = {
  HTTP: 'HTTP',
  PORTS: 'PORTS',
  HEARTBEAT: 'HEARTBEAT',
} as const
export type CheckKind = (typeof CheckKind)[keyof typeof CheckKind]

export const RunOutcome = {
  SUCCESS: 'SUCCESS',
  FAILED: 'FAILED',
  TIMED_OUT: 'TIMED_OUT',
  RESTARTED: 'RESTARTED',
  MISSED: 'MISSED',
} as const
export type RunOutcome = (typeof RunOutcome)[keyof typeof RunOutcome]

export const HistoryRange = {
  DAY: 'DAY',
  WEEK: 'WEEK',
  MONTH: 'MONTH',
  QUARTER: 'QUARTER',
  YEAR: 'YEAR',
} as const
export type HistoryRange = (typeof HistoryRange)[keyof typeof HistoryRange]

const status = z.enum(CheckStatus)
const instant = z.iso.datetime()

const sourceSchema = z.object({
  id: z.string(),
  name: z.string(),
  lastSeenAt: instant.nullable(),
  stale: z.boolean(),
})

const checkSchema = z.object({
  source: z.string(),
  id: z.string(),
  kind: z.enum(CheckKind),
  name: z.string(),
  group: z.string(),
  target: z.string(),
  status,
  since: instant.nullable(),
  checkedAt: instant.nullable(),
  durationMs: z.number().nullable(),
  message: z.string().nullable(),
  availability: z.number().nullable(),
  history: z.array(status),
})

export const statusViewSchema = z.object({
  title: z.string(),
  zone: z.string(),
  generatedAt: instant,
  range: z.enum(HistoryRange),
  bars: z.array(instant),
  sources: z.array(sourceSchema),
  checks: z.array(checkSchema),
})

export const checkDetailsSchema = z.object({
  results: z.array(
    z.object({
      at: instant,
      status,
      durationMs: z.number().nullable(),
      message: z.string().nullable(),
      maintenance: z.boolean(),
    }),
  ),
  runs: z.array(
    z.object({
      startedAt: instant.nullable(),
      finishedAt: instant.nullable(),
      dueAt: instant.nullable(),
      durationMs: z.number().nullable(),
      outcome: z.enum(RunOutcome).nullable(),
      message: z.string().nullable(),
    }),
  ),
})

export type StatusView = z.infer<typeof statusViewSchema>
export type Source = z.infer<typeof sourceSchema>
export type Check = z.infer<typeof checkSchema>
export type CheckDetails = z.infer<typeof checkDetailsSchema>
export type Result = CheckDetails['results'][number]
export type Run = CheckDetails['runs'][number]
