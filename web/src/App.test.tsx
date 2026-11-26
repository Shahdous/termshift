import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { afterEach, vi } from 'vitest'
import App from './App'

afterEach(() => vi.restoreAllMocks())

test('shows the message from the API', async () => {
  vi.spyOn(globalThis, 'fetch').mockResolvedValue(
    new Response(JSON.stringify({ message: 'Hello from TermShift', databaseTime: '2026-11-19T09:00:00Z' })),
  )

  render(
    <QueryClientProvider client={new QueryClient()}>
      <App />
    </QueryClientProvider>,
  )

  expect(await screen.findByText('Hello from TermShift')).toBeInTheDocument()
})
