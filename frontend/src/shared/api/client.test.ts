import { http, HttpResponse } from 'msw'
import { describe, expect, it, vi } from 'vitest'
import { apiError } from '../../test/mocks/handlers.ts'
import { server } from '../../test/mocks/server.ts'
import { ApiError } from './apiError.ts'
import { apiFetch, type AuthAdapter } from './client.ts'
import { shouldRetry } from './queryClient.ts'

function fakeAuth(): AuthAdapter {
  return {
    token: vi.fn(() => Promise.resolve('secret-token')),
    renew: vi.fn(() => Promise.resolve(null)),
    reject: vi.fn(),
  }
}

// Echoes what arrived, on any path
const echo = http.all('*', ({ request }) =>
  HttpResponse.json({ authorization: request.headers.get('Authorization') }),
)

describe('apiFetch', () => {
  it.each(['/me', '/me/tickets?status=COMPLETED'])('sends the token to %s', async (path) => {
    server.use(echo)

    await expect(apiFetch(path, { auth: fakeAuth() })).resolves.toEqual({
      authorization: 'Bearer secret-token',
    })
  })

  it.each(['/tickets?difficulty=EASY', '/profiles/me', '/auth/refresh', '/me/../tickets', '/meta'])(
    'does not send the token to %s',
    async (path) => {
      server.use(echo)

      await expect(apiFetch(path, { auth: fakeAuth() })).resolves.toEqual({ authorization: null })
    },
  )

  it('turns the error body into an ApiError', async () => {
    server.use(http.get('/api/tickets/9', () => apiError(404, 'TICKET_NOT_FOUND')))

    const error = await apiFetch('/tickets/9').catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 404, code: 'TICKET_NOT_FOUND', path: '/api/tickets/9' })
  })

  it('copes with a proxy that answers HTML and with a network failure', async () => {
    server.use(
      http.get('/api/tickets/1', () => new HttpResponse('<html></html>', { status: 502 })),
      http.get('/api/tickets/2', () => HttpResponse.error()),
    )

    await expect(apiFetch('/tickets/1')).rejects.toMatchObject({
      status: 502,
      code: 'UNKNOWN_ERROR',
    })
    await expect(apiFetch('/tickets/2')).rejects.toMatchObject({
      status: 0,
      code: 'NETWORK_ERROR',
    })
  })

  it('returns nothing for 204', async () => {
    await expect(apiFetch('/auth/logout', { method: 'POST' })).resolves.toBeUndefined()
  })

  it('ends the session on INVALID_TOKEN, without trying to renew', async () => {
    server.use(http.get('/api/me', () => apiError(401, 'INVALID_TOKEN')))
    const auth = fakeAuth()

    await expect(apiFetch('/me', { auth })).rejects.toMatchObject({ code: 'INVALID_TOKEN' })

    expect(auth.reject).toHaveBeenCalledOnce()
    expect(auth.renew).not.toHaveBeenCalled()
  })
})

describe('query retry policy', () => {
  const error = (status: number) => new ApiError(status, 'X', 'x', '/')

  it('retries network and server failures once, and never a 4xx', () => {
    expect(shouldRetry(0, error(0))).toBe(true)
    expect(shouldRetry(0, error(503))).toBe(true)
    expect(shouldRetry(1, error(503))).toBe(false)
    expect(shouldRetry(0, error(401))).toBe(false)
    expect(shouldRetry(0, error(404))).toBe(false)
    expect(shouldRetry(0, error(429))).toBe(false)
  })
})
