import { render, screen } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { StrictMode } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { apiFetch } from '../../shared/api/client.ts'
import { createQueryClient } from '../../shared/api/queryClient.ts'
import { apiError } from '../../test/mocks/handlers.ts'
import { server } from '../../test/mocks/server.ts'
import { SessionProvider } from './components/SessionProvider.tsx'
import { useSession } from './hooks/useSession.ts'
import { CHANNEL_NAME, createSession, type Session, type SessionEvent } from './session.ts'

const user = { githubId: 1, username: 'anasouza', avatarUrl: null, name: 'Ana Souza' }

// A fake API that rotates tokens and records what reaches it
function fakeApi() {
  const api = {
    calls: [] as string[],
    authorizations: [] as (string | null)[],
    valid: '',
    issued: 0,
    running: 0,
    maxRunning: 0,
    // Holds refresh answers until released, to create races on purpose
    gate: Promise.resolve(),
    hold() {
      let release = () => {}
      api.gate = new Promise<void>((resolve) => {
        release = resolve
      })
      return release
    },
    count: (name: string) => api.calls.filter((call) => call === name).length,
    expire: () => {
      api.valid = 'none'
    },
  }

  server.use(
    http.post('/api/auth/refresh', async () => {
      api.calls.push('refresh')
      api.maxRunning = Math.max(api.maxRunning, ++api.running)
      await api.gate
      api.running -= 1
      api.issued += 1
      api.valid = `secret-token-${String(api.issued)}`
      return HttpResponse.json({ accessToken: api.valid, expiresIn: 900 })
    }),
    http.post('/api/auth/logout', () => {
      api.calls.push('logout')
      return new HttpResponse(null, { status: 204 })
    }),
    http.get('/api/me', () => HttpResponse.json(user)),
    http.get('/api/me/tickets', ({ request }) => {
      const sent = request.headers.get('Authorization')
      api.authorizations.push(sent)
      return sent === `Bearer ${api.valid}` ? HttpResponse.json([]) : apiError(401, 'TOKEN_EXPIRED')
    }),
  )
  return api
}

// Web Locks does not exist in jsdom: same contract, one holder at a time
function installLocks() {
  let tail: Promise<unknown> = Promise.resolve()
  Object.defineProperty(navigator, 'locks', {
    configurable: true,
    value: {
      request: (_name: string, task: () => Promise<unknown>) => {
        const result = tail.then(task)
        tail = result.catch(() => undefined)
        return result
      },
    },
  })
}

const sessions: Session[] = []

function newTab() {
  const queryClient = createQueryClient()
  const session = createSession(queryClient)
  const events: SessionEvent[] = []
  session.onEvent((event) => events.push(event))
  sessions.push(session)
  return { queryClient, session, events }
}

async function loggedInTab() {
  const tab = newTab()
  await tab.session.restore()
  expect(tab.session.getState().status).toBe('authenticated')
  tab.queryClient.setQueryData(['private'], 'data of this user')
  return tab
}

const myTickets = () => apiFetch('/me/tickets')

beforeEach(installLocks)
afterEach(() => {
  sessions.splice(0).forEach((session) => {
    session.dispose()
  })
  Reflect.deleteProperty(navigator, 'locks')
})

describe('restore', () => {
  it('loads the user from the cookie', async () => {
    fakeApi()
    const { session } = await loggedInTab()

    expect(session.getState().user).toEqual(user)
  })

  it('treats a visitor without cookie as anonymous, without error or redirect', async () => {
    const { session, events } = newTab()

    await session.restore()

    expect(session.getState()).toEqual({ status: 'anonymous', user: null })
    expect(events).toEqual([])
  })

  it('does not repeat the refresh by itself when the API is down, only on request', async () => {
    let calls = 0
    server.use(
      http.post('/api/auth/refresh', () => {
        calls += 1
        return new HttpResponse('<html>Bad gateway</html>', { status: 502 })
      }),
    )
    const { session } = newTab()

    await session.restore()
    await session.restore()

    expect(session.getState().status).toBe('unavailable')
    expect(calls).toBe(1)
    await session.retry()
    expect(calls).toBe(2)
  })

  it('runs once under React strict mode', async () => {
    const api = fakeApi()
    const { session } = newTab()
    function Status() {
      return <p>{useSession().status}</p>
    }

    render(
      <StrictMode>
        <MemoryRouter>
          <SessionProvider session={session}>
            <Status />
          </SessionProvider>
        </MemoryRouter>
      </StrictMode>,
    )

    expect(await screen.findByText('authenticated')).toBeInTheDocument()
    expect(api.count('refresh')).toBe(1)
  })
})

describe('renewal', () => {
  it('makes a single refresh for requests that expire together', async () => {
    const api = fakeApi()
    await loggedInTab()
    api.expire()

    await expect(Promise.all([myTickets(), myTickets(), myTickets()])).resolves.toHaveLength(3)

    expect(api.count('refresh')).toBe(2)
  })

  it('does not refresh again for a refusal that arrives after the renewal', async () => {
    const api = fakeApi()
    const { session } = await loggedInTab()
    const stale = await session.auth.token()
    api.expire()
    await myTickets()

    await expect(session.auth.renew(stale)).resolves.toBe('secret-token-2')

    expect(api.count('refresh')).toBe(2)
  })

  it('repeats only once and then gives the session up, without loops', async () => {
    const api = fakeApi()
    const { session, events } = await loggedInTab()
    let requests = 0
    server.use(
      http.get('/api/me/tickets', () => {
        requests += 1
        return apiError(401, 'TOKEN_EXPIRED')
      }),
    )

    await expect(myTickets()).rejects.toMatchObject({ code: 'TOKEN_EXPIRED' })

    expect(requests).toBe(2)
    expect(api.count('refresh')).toBe(2)
    expect(session.getState().status).toBe('expired')
    expect(events).toEqual(['expired'])
  })

  it('expires once and clears the cache when the refresh is refused', async () => {
    const api = fakeApi()
    const { session, queryClient, events } = await loggedInTab()
    api.expire()
    server.use(http.post('/api/auth/refresh', () => apiError(401, 'INVALID_REFRESH_TOKEN')))

    const results = await Promise.allSettled([myTickets(), myTickets()])

    expect(results.map((result) => result.status)).toEqual(['rejected', 'rejected'])
    expect(session.getState().status).toBe('expired')
    expect(events).toEqual(['expired'])
    expect(queryClient.getQueryData(['private'])).toBeUndefined()
  })

  it('sends the user to the expired page', async () => {
    fakeApi()
    const { session } = newTab()
    render(
      <MemoryRouter>
        <SessionProvider session={session}>
          <Routes>
            <Route path="/" element={<p>home</p>} />
            <Route path="/sessao-expirada" element={<p>expired page</p>} />
          </Routes>
        </SessionProvider>
      </MemoryRouter>,
    )
    await vi.waitFor(() => {
      expect(session.getState().status).toBe('authenticated')
    })

    session.auth.reject()

    expect(await screen.findByText('expired page')).toBeInTheDocument()
  })

  it('never runs two refreshes at once, even from two tabs', async () => {
    const api = fakeApi()
    const first = newTab()
    const second = newTab()
    const release = api.hold()

    const both = Promise.all([first.session.restore(), second.session.restore()])
    await vi.waitFor(() => {
      expect(api.count('refresh')).toBe(1)
    })
    release()
    await both

    expect(api.count('refresh')).toBe(2)
    expect(api.maxRunning).toBe(1)
  })
})

describe('logout', () => {
  it('calls the API, clears the cache and stops sending the token', async () => {
    const api = fakeApi()
    const { session, queryClient, events } = await loggedInTab()

    await session.logout()

    expect(api.count('logout')).toBe(1)
    expect(session.getState().status).toBe('anonymous')
    expect(queryClient.getQueryData(['private'])).toBeUndefined()
    expect(events).toEqual(['logged-out'])
    await expect(myTickets()).rejects.toBeDefined()
    expect(api.authorizations.at(-1)).toBeNull()
  })

  it('keeps the session when the API does not confirm', async () => {
    fakeApi()
    const { session } = await loggedInTab()
    server.use(http.post('/api/auth/logout', () => apiError(500, 'INTERNAL_ERROR')))

    await expect(session.logout()).rejects.toMatchObject({ code: 'INTERNAL_ERROR' })

    expect(session.getState().status).toBe('authenticated')
  })

  it('waits for a pending refresh and does not let it bring the session back', async () => {
    const api = fakeApi()
    const { session, events } = await loggedInTab()
    api.expire()
    const release = api.hold()
    const request = myTickets().catch(() => 'failed')
    await vi.waitFor(() => {
      expect(api.count('refresh')).toBe(2)
    })

    const logout = session.logout()
    // Time enough for a logout that did not wait to reach the API
    await new Promise((resolve) => setTimeout(resolve, 50))
    expect(api.count('logout')).toBe(0)
    release()
    await Promise.all([logout, request])

    expect(api.calls).toEqual(['refresh', 'refresh', 'logout'])
    expect(session.getState().status).toBe('anonymous')
    await expect(session.auth.token()).resolves.toBeNull()
    expect(events).toEqual(['logged-out'])
  })

  it('tells the other tabs, which clean up without calling the API again', async () => {
    const api = fakeApi()
    const first = await loggedInTab()
    const second = await loggedInTab()
    const messages: unknown[] = []
    const spy = new BroadcastChannel(CHANNEL_NAME)
    spy.onmessage = (message) => messages.push(message.data)

    await first.session.logout()

    await vi.waitFor(() => {
      expect(second.session.getState().status).toBe('anonymous')
      expect(messages).toHaveLength(1)
    })
    spy.close()
    expect(second.events).toEqual(['logged-out'])
    expect(second.queryClient.getQueryData(['private'])).toBeUndefined()
    await expect(second.session.auth.token()).resolves.toBeNull()
    expect(api.count('logout')).toBe(1)
    expect(messages).toEqual([{ type: 'logout' }])
  })
})

describe('token secrecy', () => {
  it('never reaches storage, logs, the URL or the React state', async () => {
    const api = fakeApi()
    const stored = vi.spyOn(Storage.prototype, 'setItem')
    const logs = (['log', 'info', 'warn', 'error', 'debug'] as const).map((level) =>
      vi.spyOn(console, level),
    )
    const { session } = await loggedInTab()
    api.expire()
    await myTickets()
    const state = JSON.stringify(session.getState())
    await session.logout()

    expect(stored).not.toHaveBeenCalled()
    expect(JSON.stringify(logs.flatMap((spy) => spy.mock.calls))).not.toContain('secret-token')
    expect(window.location.href).not.toContain('secret-token')
    expect(state).not.toContain('secret-token')
    expect(document.cookie).not.toContain('secret-token')
    vi.restoreAllMocks()
  })
})
