import { Text, VisuallyHidden } from '@mantine/core'
import { useState } from 'react'
import type { ReactElement } from 'react'
import { formatDateTime, formatPercent, StatusBadge } from '../../shared/ui'
import { DetailsPanel } from './DetailsPanel'
import { HistoryBars } from './HistoryBars'
import { RANGE_PERIOD, STATE_OF, STATUS_HINT, STATUS_LABEL } from './labels'
import { CheckStatus } from './model'
import type { Check, StatusView } from './model'

interface CheckRowProps {
  check: Check
  view: StatusView
}

function hintOf(check: Check, view: StatusView): string {
  const since = check.since === null ? '' : `, od ${formatDateTime(check.since, view.zone)}`
  const hint = `${STATUS_LABEL[check.status]}: ${STATUS_HINT[check.status]}${since}`
  return `${hint}. Procent to dostępność, ${RANGE_PERIOD[view.range]}.`
}

/** The words under the bars: every state but "up" says its name, then what happened. */
function messageOf(check: Check): string | null {
  if (check.status === CheckStatus.UP) {
    return null
  }
  const word = STATUS_LABEL[check.status]
  const label = word.charAt(0).toUpperCase() + word.slice(1)
  return check.message === null ? label : `${label}: ${check.message}`
}

/** One check: availability, name and history; it opens to the details. */
export function CheckRow({ check, view }: CheckRowProps): ReactElement {
  const [opened, setOpened] = useState(false)
  const message = messageOf(check)
  return (
    <details
      className="check"
      data-state={STATE_OF[check.status]}
      open={opened}
      onToggle={(event) => {
        setOpened(event.currentTarget.open)
      }}
    >
      <summary>
        <span className="check-pill">
          <StatusBadge
            state={STATE_OF[check.status]}
            label={formatPercent(check.availability)}
            hint={hintOf(check, view)}
          />
          <VisuallyHidden>{STATUS_LABEL[check.status]}</VisuallyHidden>
        </span>
        <span className="check-who">
          <Text component="span" fw={600} display="block">
            {check.name}
          </Text>
          <Text component="span" size="xs" c="dimmed" display="block">
            {check.target}
          </Text>
        </span>
        <HistoryBars check={check} view={view} />
        {message === null ? null : (
          <Text component="span" size="sm" className="check-message">
            {message}
          </Text>
        )}
      </summary>
      {opened ? (
        <div className="check-details">
          <DetailsPanel check={check} view={view} />
        </div>
      ) : null}
    </details>
  )
}
