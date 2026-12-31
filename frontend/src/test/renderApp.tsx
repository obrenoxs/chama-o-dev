import { QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { StrictMode } from 'react'
import { MemoryRouter, useLocation } from 'react-router'
import { App } from '../app/App.tsx'
import { SessionProvider } from '../features/auth/components/SessionProvider.tsx'
import { createSession } from '../features/auth/session.ts'
import { createQueryClient } from '../shared/api/queryClient.ts'
import { server } from './mocks/server.ts'

export const testUser = { githubId: 1, username: 'anasouza', avatarUrl: null, name: 'Ana Souza' }

export function loggedIn() {
  server.use(
    http.post('/api/auth/refresh', () =>
      HttpResponse.json({ accessToken: 'secret-token', expiresIn: 900 }),
    ),
    http.get('/api/me', () => HttpResponse.json(testUser)),
    // No tickets unless the test says otherwise
    http.get('/api/me/tickets', () => HttpResponse.json([])),
  )
}

function Address() {
  const { pathname, search } = useLocation()
  return <output aria-label="address">{pathname + search}</output>
}

// The whole app, as main.tsx mounts it, on a memory router
export function renderApp(path: string) {
  const queryClient = createQueryClient()
  const session = createSession(queryClient)
  const view = render(
    <StrictMode>
      <QueryClientProvider client={queryClient}>
        <MemoryRouter initialEntries={[path]}>
          <SessionProvider session={session}>
            <App />
            <Address />
          </SessionProvider>
        </MemoryRouter>
      </QueryClientProvider>
    </StrictMode>,
  )
  return { ...view, session }
}
