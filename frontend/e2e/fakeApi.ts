import type { Page } from '@playwright/test'
import type { TicketDetailResponse, UserTicketResponse } from '../src/shared/api/types.ts'

export const ticket: TicketDetailResponse = {
  id: 1,
  title: 'Estorno de pedido não devolve o estoque',
  shortDescription: 'Pedidos cancelados deixam o estoque incorreto.',
  type: 'BUG',
  difficulty: 'MEDIUM',
  tags: ['jpa'],
  templateRepositoryUrl: 'https://github.com/chamaodev-chamados/chamado-001-estorno-de-pedido',
}

const page = (content: unknown[]) => ({ content, page: 0, size: 10, totalElements: content.length, totalPages: 1 })

/*
 * Answers every API call in the browser: nothing reaches a back-end. Returns the calls
 * that no rule expected, which the test requires to be none.
 */
export async function fakeApi(browser: Page, { logged }: { logged: boolean }) {
  const unexpected: string[] = []
  let record: UserTicketResponse | undefined

  await browser.route(
    (url) => url.pathname.startsWith('/api/'),
    async (route) => {
      const request = route.request()
      const url = new URL(request.url())
      const call = `${request.method()} ${url.pathname}`
      const json = (body: unknown, status = 200) => route.fulfill({ status, json: body })

      switch (call) {
        case 'POST /api/auth/refresh':
          return logged
            ? json({ accessToken: 'fake', expiresIn: 900 })
            : json({ code: 'INVALID_REFRESH_TOKEN' }, 401)
        case 'GET /api/me':
          return json({ githubId: 1, username: 'anasouza', name: 'Ana Souza', avatarUrl: null })
        case 'GET /api/tickets':
          // Only the medium level has a ticket, so the filter makes a difference
          return json(page(url.searchParams.get('difficulty') === 'MEDIUM' ? [ticket] : []))
        case 'GET /api/tickets/1':
          return json(ticket)
        case 'GET /api/me/tickets':
          return json(record ? [record] : [])
        case 'POST /api/me/tickets/1/start':
          record = {
            ...ticket,
            ticketId: ticket.id,
            status: 'IN_PROGRESS',
            startedAt: '2026-12-10T12:00:00Z',
            completedAt: null,
            solutionUrl: null,
            ciStatus: null,
            ciCheckedAt: null,
          }
          return json(record, 201)
        case 'POST /api/me/tickets/1/complete': {
          const { solutionUrl } = request.postDataJSON() as { solutionUrl: string }
          if (!record) {
            return json({ code: 'TICKET_NOT_IN_PROGRESS' }, 409)
          }
          record = {
            ...record,
            status: 'COMPLETED',
            completedAt: '2026-12-11T12:00:00Z',
            solutionUrl,
            ciStatus: 'PASSING',
            ciCheckedAt: '2026-12-11T12:00:00Z',
          }
          return json(record)
        }
        default:
          unexpected.push(call)
          return json({ code: 'INTERNAL_ERROR' }, 500)
      }
    },
  )

  return unexpected
}
