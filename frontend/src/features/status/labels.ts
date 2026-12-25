import { StatusState } from '../../shared/ui'
import { CheckStatus, HistoryRange, RunOutcome } from './model'

export const STATE_OF: Record<CheckStatus, StatusState> = {
  [CheckStatus.UP]: StatusState.UP,
  [CheckStatus.WARN]: StatusState.DEGRADED,
  [CheckStatus.DOWN]: StatusState.DOWN,
  [CheckStatus.UNKNOWN]: StatusState.UNKNOWN,
  [CheckStatus.MAINTENANCE]: StatusState.MAINTENANCE,
}

export const STATUS_LABEL: Record<CheckStatus, string> = {
  [CheckStatus.UP]: 'działa',
  [CheckStatus.WARN]: 'uwaga',
  [CheckStatus.DOWN]: 'awaria',
  [CheckStatus.UNKNOWN]: 'brak danych',
  [CheckStatus.MAINTENANCE]: 'prace',
}

/** The tooltip of a status badge. */
export const STATUS_HINT: Record<CheckStatus, string> = {
  [CheckStatus.UP]: 'Ostatnie sprawdzenie się powiodło',
  [CheckStatus.WARN]: 'Działa, ale wymaga uwagi',
  [CheckStatus.DOWN]: 'Sprawdzenie się nie powiodło',
  [CheckStatus.UNKNOWN]: 'Nie ma świeżego wyniku',
  [CheckStatus.MAINTENANCE]: 'Zaplanowana przerwa: bez powiadomień',
}

export const OUTCOME_LABEL: Record<RunOutcome, string> = {
  [RunOutcome.SUCCESS]: 'sukces',
  [RunOutcome.FAILED]: 'błąd',
  [RunOutcome.TIMED_OUT]: 'bez zakończenia',
  [RunOutcome.RESTARTED]: 'przerwany nowym startem',
  [RunOutcome.MISSED]: 'brak pingu',
}

export const RANGE_LABEL: Record<HistoryRange, string> = {
  [HistoryRange.DAY]: 'Dzień',
  [HistoryRange.WEEK]: 'Tydzień',
  [HistoryRange.MONTH]: 'Miesiąc',
  [HistoryRange.QUARTER]: '3 mies.',
  [HistoryRange.YEAR]: 'Rok',
}

/** The period in words, for tooltips and screen readers. */
export const RANGE_PERIOD: Record<HistoryRange, string> = {
  [HistoryRange.DAY]: 'ostatnia doba',
  [HistoryRange.WEEK]: 'ostatnie 7 dni',
  [HistoryRange.MONTH]: 'ostatnie 30 dni',
  [HistoryRange.QUARTER]: 'ostatnie 3 miesiące',
  [HistoryRange.YEAR]: 'ostatni rok',
}
