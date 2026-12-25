import { MantineProvider } from '@mantine/core'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import type { ReactElement } from 'react'
import { StatusPage } from '../features/status'
import { createAppTheme, uptimeExtension } from '../shared/theme'

const appTheme = createAppTheme({ extensions: [uptimeExtension] })

interface AppProps {
  queryClient?: QueryClient
}

const defaultClient = new QueryClient()

export default function App({ queryClient = defaultClient }: AppProps): ReactElement {
  return (
    <MantineProvider
      theme={appTheme.theme}
      cssVariablesResolver={appTheme.cssVariablesResolver}
      defaultColorScheme="auto"
    >
      <QueryClientProvider client={queryClient}>
        <StatusPage />
      </QueryClientProvider>
    </MantineProvider>
  )
}
