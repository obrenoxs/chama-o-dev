import { http, HttpResponse } from 'msw'
import type { TicketSummaryResponse } from '../../shared/api/types.ts'

const titles = ['Estorno sem estoque', 'Validar CPF no cadastro', 'Paginação repetida', 'Cupom vencido aceito']

// 12 easy (two pages), 3 medium of type FEATURE (so MEDIUM + BUG is empty) and no hard one
export const sampleTickets: TicketSummaryResponse[] = Array.from({ length: 15 }, (_, index) => ({
  id: index + 1,
  title: `${titles[index % titles.length] ?? ''} ${String(index + 1)}`,
  shortDescription: 'Chamado de exemplo',
  type: index >= 12 || index % 2 === 1 ? 'FEATURE' : 'BUG',
  difficulty: index >= 12 ? 'MEDIUM' : 'EASY',
  tags: index % 2 === 0 ? ['spring-data', 'testes'] : ['validation'],
}))

// Filters and paginates as the API does
export function ticketPage(request: Request, tickets = sampleTickets) {
  const query = new URL(request.url).searchParams
  const page = Number(query.get('page') ?? 0)
  const size = Number(query.get('size') ?? 10)
  const found = tickets.filter(
    (ticket) =>
      ticket.difficulty === query.get('difficulty') && (!query.has('type') || ticket.type === query.get('type')),
  )
  return HttpResponse.json({
    content: found.slice(page * size, (page + 1) * size),
    page,
    size,
    totalElements: found.length,
    totalPages: Math.ceil(found.length / size),
  })
}

// Data for dev:mock only: tests declare what they need
export const demoHandlers = [http.get('/api/tickets', ({ request }) => ticketPage(request))]
