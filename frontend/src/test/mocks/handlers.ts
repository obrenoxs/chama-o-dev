import { http, HttpResponse } from 'msw'

export const handlers = [
  http.get('/api/tickets', () =>
    HttpResponse.json({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 }),
  ),
]
