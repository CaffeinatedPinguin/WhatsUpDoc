/**
 * Extension: uptime monitor states.
 *
 * The five base states alias the general core statuses, so there is one
 * palette and the brand colour never overrides them.
 */
import type { ThemeExtension } from '../tokens/extension'
import { rem } from '../tokens/types'

const state = (name: string, status: string): Record<`--${string}`, string> => ({
  [`--app-state-${name}-solid`]: `var(--app-color-status-${status}-solid)`,
  [`--app-state-${name}-text`]: `var(--app-color-status-${status}-text)`,
  [`--app-state-${name}-bg`]: `var(--app-color-status-${status}-bg)`,
  [`--app-state-${name}-on-solid`]: `var(--app-color-status-${status}-on-solid)`,
})

const states = {
  ...state('up', 'success'),
  ...state('degraded', 'warning'),
  ...state('down', 'danger'),
  ...state('unknown', 'neutral'),
  ...state('maintenance', 'info'),
  // Checks that do not measure (paused, configuring, waiting).
  '--app-state-idle-icon': 'var(--app-color-text-muted)',
  // A day marker with an incident: a non-colour carrier of information.
  '--app-state-marker': 'var(--app-color-text-heading)',
} as const

export const uptimeExtension: ThemeExtension = {
  name: 'uptime',
  shared: {
    '--app-layout-statuspage-max': rem(880),
    '--app-size-history-bar': rem(32),
  },
  light: {
    ...states,
  },
  dark: {
    ...states,
  },
  semanticColors: {
    up: '--app-state-up',
    degraded: '--app-state-degraded',
    down: '--app-state-down',
    unknown: '--app-state-unknown',
    maintenance: '--app-state-maintenance',
  },
}
