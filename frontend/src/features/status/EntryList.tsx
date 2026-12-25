import { Text } from '@mantine/core'
import type { ReactElement } from 'react'
import { formatDateTime, formatDuration } from '../../shared/ui'

/** One result of a check, or one run of a job. */
export interface Entry {
  readonly at: string | null
  readonly label: string
  readonly durationMs: number | null
  readonly message: string | null
}

interface EntryListProps {
  title: string
  entries: readonly Entry[]
  zone: string
}

/** A list, not a table: on a phone a long message wraps under its time instead of being cut off. */
export function EntryList({ title, entries, zone }: EntryListProps): ReactElement {
  return (
    <ul className="entries" aria-label={title}>
      {entries.map((entry) => (
        <li key={`${String(entry.at)}-${entry.label}`}>
          <Text component="span" size="sm" className="check-line">
            <span>{formatDateTime(entry.at, zone)}</span>
            <span>
              {entry.label}
              {entry.durationMs === null ? null : ` · ${formatDuration(entry.durationMs)}`}
            </span>
          </Text>
          {entry.message === null ? null : (
            <Text size="sm" c="dimmed">
              {entry.message}
            </Text>
          )}
        </li>
      ))}
    </ul>
  )
}
