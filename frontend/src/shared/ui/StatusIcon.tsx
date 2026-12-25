import {
  IconAlertTriangle,
  IconCircleCheck,
  IconHelpCircle,
  IconOctagon,
  IconTool,
} from '@tabler/icons-react'
import type { ComponentType, ReactElement } from 'react'
import { StatusState } from './statusState'

const stateIcons: Record<StatusState, ComponentType<{ size?: string; 'aria-hidden'?: boolean }>> = {
  [StatusState.UP]: IconCircleCheck,
  [StatusState.DEGRADED]: IconAlertTriangle,
  [StatusState.DOWN]: IconOctagon,
  [StatusState.UNKNOWN]: IconHelpCircle,
  [StatusState.MAINTENANCE]: IconTool,
}

/** The shape of a state; the text next to it says the same. */
export function StatusIcon({ state, size }: { state: StatusState; size: string }): ReactElement {
  const Icon = stateIcons[state]
  return <Icon size={size} aria-hidden />
}
