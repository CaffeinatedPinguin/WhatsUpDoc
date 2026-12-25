import type { ReactElement } from 'react'
import { formatDate, formatMoment, formatPercent } from '../../shared/ui'
import { RANGE_PERIOD, STATE_OF, STATUS_LABEL } from './labels'
import type { Check, StatusView } from './model'
import { TIMED_RANGES } from './view'

interface HistoryBarsProps {
  check: Check
  view: StatusView
}

/** One bar per slice of the range; a problem carries a dot too, so colour is not the only sign. */
export function HistoryBars({ check, view }: HistoryBarsProps): ReactElement {
  const format = TIMED_RANGES.includes(view.range) ? formatMoment : formatDate
  const availability = formatPercent(check.availability)
  const label = `Historia: ${RANGE_PERIOD[view.range]}, dostępność ${availability}`
  return (
    <span className="history" role="img" aria-label={label}>
      {view.bars.map((start, index) => {
        const status = check.history[index] ?? 'UNKNOWN'
        return (
          <span
            key={start}
            className="history-bar"
            data-state={STATE_OF[status]}
            title={`od ${format(start, view.zone)}: ${STATUS_LABEL[status]}`}
          />
        )
      })}
    </span>
  )
}
