import { Stack, Text } from '@mantine/core'
import type { ReactElement } from 'react'
import { formatDuration, formatMoment } from '../../shared/ui'
import type { Result } from './model'

interface ResponseChartProps {
  /** Newest first, as the server sends them. */
  results: readonly Result[]
  zone: string
}

const WIDTH = 600

const HEIGHT = 90

const MARGIN = 4

/** One time is not a line. */
const MIN_POINTS = 2

/** Times of the latest checks as an area, oldest on the left. */
export function ResponseChart({ results, zone }: ResponseChartProps): ReactElement | null {
  const timed = results
    .flatMap((result) =>
      result.durationMs === null ? [] : [{ at: result.at, time: result.durationMs }],
    )
    .reverse()
  const oldest = timed[0]
  if (oldest === undefined || timed.length < MIN_POINTS) {
    return null
  }
  const longest = Math.max(...timed.map(({ time }) => time), 1)
  const points = timed.map(({ time }, index) => {
    const x = (index / (timed.length - 1)) * WIDTH
    const y = HEIGHT - MARGIN - (time / longest) * (HEIGHT - MARGIN - MARGIN)
    return `${String(x)},${String(y)}`
  })
  const line = points.join(' ')
  const area = `0,${String(HEIGHT)} ${line} ${String(WIDTH)},${String(HEIGHT)}`
  const title = `Czas odpowiedzi (ostatnie sprawdzenia: ${String(timed.length)})`
  return (
    <Stack gap="xxs">
      <Text size="xs" c="dimmed">
        {title} · najdłużej {formatDuration(longest)}
      </Text>
      <svg
        className="response-chart"
        viewBox={`0 0 ${String(WIDTH)} ${String(HEIGHT)}`}
        preserveAspectRatio="none"
        role="img"
        aria-label={title}
      >
        <title>{title}</title>
        <polygon points={area} />
        <polyline points={line} />
      </svg>
      <Text component="span" size="xs" c="dimmed" className="chart-axis">
        <span>{formatMoment(oldest.at, zone)}</span>
        <span>teraz</span>
      </Text>
    </Stack>
  )
}
