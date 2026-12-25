import { Badge, Tooltip } from '@mantine/core'
import type { ReactElement } from 'react'
import { StatusIcon } from './StatusIcon'
import type { StatusState } from './statusState'

interface StatusBadgeProps {
  state: StatusState
  label: string
  /** The tooltip: what the state means. */
  hint: string
}

export function StatusBadge({ state, label, hint }: StatusBadgeProps): ReactElement {
  return (
    <Tooltip label={hint} events={{ hover: true, focus: true, touch: true }}>
      <Badge
        color={state}
        leftSection={<StatusIcon state={state} size="var(--app-size-icon-sm)" />}
      >
        {label}
      </Badge>
    </Tooltip>
  )
}
