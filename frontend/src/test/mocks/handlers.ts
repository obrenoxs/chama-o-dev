import { http, HttpResponse } from 'msw'

export const apiError = (status: number, code: string) =>
  HttpResponse.json(
    { timestamp: '2026-12-30T12:00:00Z', status, code, message: code, path: '' },
    { status },
  )

export const handlers = [
  // Default: a visitor without a session cookie
  http.post('/api/auth/refresh', () => apiError(401, 'INVALID_REFRESH_TOKEN')),
  http.post('/api/auth/logout', () => new HttpResponse(null, { status: 204 })),
  http.get('/api/tickets', () =>
    HttpResponse.json({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 }),
  ),
]
