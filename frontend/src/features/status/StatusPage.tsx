import {
  Alert,
  Container,
  Group,
  Loader,
  SegmentedControl,
  Stack,
  Text,
  Title,
} from '@mantine/core'
import { IconPlugConnectedX } from '@tabler/icons-react'
import { useEffect, useState } from 'react'
import type { ReactElement } from 'react'
import { ColorSchemeToggle, StatusIcon } from '../../shared/ui'
import { REFRESH_SECONDS, useStatus } from './api'
import { CheckRow } from './CheckRow'
import { RANGE_LABEL, STATE_OF, STATUS_HINT } from './labels'
import { HistoryRange } from './model'
import type { StatusView } from './model'
import { headlineOf, sectionsOf } from './view'
import './status.css'

const rangeOptions = Object.values(HistoryRange).map((range) => ({
  value: range,
  label: RANGE_LABEL[range],
}))

function Banner({ view }: { view: StatusView }): ReactElement {
  const headline = headlineOf(view)
  const state = STATE_OF[headline.status]
  const icon = (
    <span title={STATUS_HINT[headline.status]}>
      <StatusIcon state={state} size="var(--app-size-icon-lg)" />
    </span>
  )
  return (
    <Alert color={state} icon={icon} title={headline.title} className="banner">
      {headline.details}
    </Alert>
  )
}

function Sections({ view }: { view: StatusView }): ReactElement {
  return (
    <>
      {sectionsOf(view).map((section) => (
        <section key={section.key} aria-label={section.title}>
          <Group gap="xs" align="baseline" mb="xs">
            <Title order={2} className="section-title">
              {section.title}
            </Title>
            {section.note === null ? null : (
              <Text size="xs" c="dimmed">
                {section.note}
              </Text>
            )}
          </Group>
          {section.checks.map((check) => (
            <CheckRow key={`${check.source}/${check.id}`} check={check} view={view} />
          ))}
        </section>
      ))}
    </>
  )
}

/** The whole application: one public page that refreshes itself. */
export function StatusPage(): ReactElement {
  const [range, setRange] = useState<HistoryRange>(HistoryRange.DAY)
  const { data, isError } = useStatus(range)
  const title = data?.title

  useEffect(() => {
    if (title !== undefined) {
      document.title = `${title} · status`
    }
  }, [title])

  return (
    <Container size="md" py="lg" component="main">
      <Stack gap="md">
        <Group justify="space-between">
          <Title order={1} className="page-title">
            {title ?? 'Status'}
          </Title>
          <ColorSchemeToggle />
        </Group>
        {isError ? (
          <Alert color="down" icon={<IconPlugConnectedX aria-hidden />} title="Brak połączenia">
            Nie można pobrać statusu. {data === undefined ? '' : 'Widoczne są ostatnie dane.'}
          </Alert>
        ) : null}
        {data === undefined && !isError ? <Loader aria-label="Wczytywanie" /> : null}
        {data === undefined ? null : <Banner view={data} />}
        <SegmentedControl
          size="xs"
          className="range-switch"
          value={range}
          onChange={(next) => {
            const chosen = rangeOptions.find((option) => option.value === next)
            setRange(chosen?.value ?? HistoryRange.DAY)
          }}
          data={rangeOptions}
          aria-label="Zakres historii"
          title={`Zakres historii i dostępności; strona odświeża się co ${String(REFRESH_SECONDS)} s`}
        />
        {data === undefined ? null : <Sections view={data} />}
      </Stack>
    </Container>
  )
}
