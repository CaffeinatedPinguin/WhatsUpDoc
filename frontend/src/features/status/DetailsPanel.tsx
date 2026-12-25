import { Loader, Stack, Text } from '@mantine/core'
import type { ReactElement } from 'react'
import { formatDateTime, formatDuration, formatPercent } from '../../shared/ui'
import { useCheckDetails } from './api'
import { EntryList } from './EntryList'
import type { Entry } from './EntryList'
import { OUTCOME_LABEL, RANGE_PERIOD, STATUS_LABEL } from './labels'
import { CheckKind } from './model'
import type { Check, Result, Run, StatusView } from './model'
import { ResponseChart } from './ResponseChart'
import { averageOf } from './view'

const SHOWN_ENTRIES = 10

function resultEntry(result: Result): Entry {
  return {
    at: result.at,
    label: STATUS_LABEL[result.status],
    durationMs: result.durationMs,
    message: result.message,
  }
}

/** The time of a run is its start, its only report, or the time it was due and did not come. */
function runEntry(run: Run): Entry {
  return {
    at: run.startedAt ?? run.finishedAt ?? run.dueAt,
    label: run.outcome === null ? 'w toku' : OUTCOME_LABEL[run.outcome],
    durationMs: run.durationMs,
    message: run.message,
  }
}

function Card({ label, value }: { label: string; value: string }): ReactElement {
  return (
    <div className="card">
      <Text component="span" size="xs" c="dimmed" display="block">
        {label}
      </Text>
      <Text component="span" fw={600}>
        {value}
      </Text>
    </div>
  )
}

interface DetailsPanelProps {
  check: Check
  view: StatusView
}

/** Loaded only for an opened row. */
export function DetailsPanel({ check, view }: DetailsPanelProps): ReactElement {
  const { data, isError } = useCheckDetails(check.source, check.id)
  if (data === undefined) {
    return isError ? <Text size="sm">Nie można pobrać szczegółów.</Text> : <Loader size="sm" />
  }
  const job = check.kind === CheckKind.HEARTBEAT && data.runs.length > 0
  const entries = job ? data.runs.map(runEntry) : data.results.map(resultEntry)
  const average = averageOf(data.results.map((result) => result.durationMs))
  return (
    <Stack gap="sm">
      <div className="cards">
        <Card label="Teraz" value={formatDuration(check.durationMs)} />
        <Card label="Średnio" value={formatDuration(average)} />
        <Card label={RANGE_PERIOD[view.range]} value={formatPercent(check.availability)} />
      </div>
      <Text size="xs" c="dimmed">
        Ostatnie sprawdzenie: {formatDateTime(check.checkedAt, view.zone)}
      </Text>
      <ResponseChart results={data.results} zone={view.zone} />
      <EntryList
        title={job ? 'Ostatnie przebiegi' : 'Ostatnie wyniki'}
        entries={entries.slice(0, SHOWN_ENTRIES)}
        zone={view.zone}
      />
    </Stack>
  )
}
