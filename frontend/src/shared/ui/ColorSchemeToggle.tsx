import { SegmentedControl, useMantineColorScheme } from '@mantine/core'
import type { MantineColorScheme } from '@mantine/core'
import type { ReactElement } from 'react'

const options: { value: MantineColorScheme; label: string }[] = [
  { value: 'auto', label: 'Auto' },
  { value: 'light', label: 'Jasny' },
  { value: 'dark', label: 'Ciemny' },
]

export function ColorSchemeToggle(): ReactElement {
  const { colorScheme, setColorScheme } = useMantineColorScheme()

  return (
    <SegmentedControl
      size="xs"
      value={colorScheme}
      onChange={(next) => {
        const chosen = options.find((option) => option.value === next)
        setColorScheme(chosen?.value ?? 'auto')
      }}
      data={options}
      aria-label="Motyw"
      title="Motyw jasny, ciemny lub zgodny z systemem"
    />
  )
}
