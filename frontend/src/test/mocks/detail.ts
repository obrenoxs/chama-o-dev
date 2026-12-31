import { http, HttpResponse } from 'msw'
import { apiError } from './handlers.ts'
import { sampleTickets } from './tickets.ts'

export const detailHandler = http.get('/api/tickets/:id', ({ params }) => {
  const ticket = sampleTickets.find((candidate) => String(candidate.id) === params.id)
  return ticket
    ? HttpResponse.json({ ...ticket, templateRepositoryUrl: 'https://github.com/chama-o-dev/modelo' })
    : apiError(404, 'TICKET_NOT_FOUND')
})
