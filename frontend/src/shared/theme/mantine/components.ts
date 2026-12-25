import { rem, type MantineThemeOverride } from '@mantine/core'

/** Only what the status page draws; a component gets its settings when the page starts to use it. */
export const components: NonNullable<MantineThemeOverride['components']> = {
  Badge: {
    defaultProps: { variant: 'light', size: 'md' },
    styles: {
      root: {
        height: 'var(--app-size-badge)',
        paddingInline: rem(8),
        textTransform: 'none',
        letterSpacing: 'normal',
        fontWeight: 600,
        fontSize: 'var(--app-type-badge-size)',
        fontVariantNumeric: 'tabular-nums',
        borderRadius: 'var(--app-radius-pill)',
      },
    },
  },
  SegmentedControl: { defaultProps: { radius: 'md', size: 'sm' } },
  Title: { styles: { root: { color: 'var(--app-color-text-heading)' } } },
  Tooltip: {
    defaultProps: { multiline: true, openDelay: 300 },
    styles: {
      tooltip: {
        maxWidth: 'min(var(--app-size-tooltip-max), var(--app-size-overlay-available))',
        padding: 'var(--app-space-8) var(--app-space-12)',
        background: 'var(--app-color-surface-raised)',
        color: 'var(--app-color-text-heading)',
        border: '1px solid var(--app-color-border-soft)',
        borderRadius: 'var(--app-radius-control)',
        boxShadow: 'var(--app-shadow-popover)',
        fontSize: 'var(--app-type-metadata-size)',
        lineHeight: 'var(--app-type-metadata-line)',
        overflowWrap: 'anywhere',
      },
    },
  },
}
