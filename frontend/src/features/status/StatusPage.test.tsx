import { QueryClient } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import example from '../../../../api/status.example.json'
import App from '../../app/App'

const details = {
  results: [
    {
      at: '2026-06-10T00:00:00Z',
      status: 'DOWN',
      durationMs: null,
      message: 'Zamknięte porty: 1',
      maintenance: false,
    },
  ],
  runs: [],
}

function serve(status: unknown): void {
  vi.stubGlobal('fetch', (path: string) => {
    const body = path.startsWith('api/status') ? status : details
    return Promise.resolve(new Response(JSON.stringify(body)))
  })
}

function renderApp(): void {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(<App queryClient={queryClient} />)
}

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

describe('status page', () => {
  it('shows every check with its state', async () => {
    serve(example)

    renderApp()

    const sites = await screen.findByRole('region', { name: 'Strony' })
    expect(within(sites).getByText('Blog')).toBeDefined()
    expect(within(sites).getByText('działa')).toBeDefined()
    expect(screen.getByText('1 rzecz nie działa')).toBeDefined()
  })

  it('opens a failing check with its latest results', async () => {
    serve(example)
    renderApp()

    fireEvent.click(await screen.findByText('NAS'))

    const results = await screen.findByRole('list', { name: 'Ostatnie wyniki' })
    expect(within(results).getByText('Zamknięte porty: 1')).toBeDefined()
  })

  it('asks for the chosen range of history', async () => {
    const asked: string[] = []
    vi.stubGlobal('fetch', (path: string) => {
      asked.push(path)
      return Promise.resolve(new Response(JSON.stringify(example)))
    })
    renderApp()
    await screen.findByText('Blog')

    fireEvent.click(screen.getByRole('radio', { name: 'Rok' }))

    await screen.findByRole('radio', { name: 'Rok', checked: true })
    expect(asked).toContain('api/status?range=YEAR')
  })

  it('says that the status cannot be fetched', async () => {
    vi.stubGlobal('fetch', () => Promise.resolve(new Response('', { status: 503 })))

    renderApp()

    expect(await screen.findByText('Brak połączenia')).toBeDefined()
  })
})
