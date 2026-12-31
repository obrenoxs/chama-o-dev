import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import type { UserTicketResponse } from '../shared/api/types.ts'
import { apiError } from '../test/mocks/handlers.ts'
import { server } from '../test/mocks/server.ts'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

function ticket(ticketId: number, title: string, completed = false): UserTicketResponse {
  return {
    ticketId,
    title,
    shortDescription: 'x',
    type: 'BUG',
    difficulty: 'EASY',
    tags: [],
    status: completed ? 'COMPLETED' : 'IN_PROGRESS',
    startedAt: '2026-12-01T12:00:00Z',
    completedAt: completed ? '2026-12-05T12:00:00Z' : null,
    solutionUrl: completed ? 'https://github.com/anasouza/x' : null,
    ciStatus: completed ? 'FAILING' : null,
    ciCheckedAt: completed ? '2026-12-05T12:00:00Z' : null,
  }
}

function myTickets(inProgress: UserTicketResponse[], completed: UserTicketResponse[]) {
  loggedIn()
  server.use(
    http.get('/api/me/tickets', ({ request }) =>
      HttpResponse.json(new URL(request.url).searchParams.get('status') === 'COMPLETED' ? completed : inProgress),
    ),
  )
}

describe('my tickets', () => {
  it('separates what is in progress from what is completed', async () => {
    myTickets([ticket(14, 'Estorno'), ticket(21, 'Cupom')], [ticket(7, 'CPF', true)])
    renderApp('/meus-chamados')

    const current = await screen.findByRole('region', { name: 'Em andamento' })
    expect(within(current).getByRole('link', { name: 'Continuar: Estorno' })).toHaveAttribute('href', '/chamados/14')

    const done = screen.getByRole('region', { name: 'Concluídos' })
    expect(within(done).getByText('CI falhando')).toBeInTheDocument()
    expect(within(done).getByText('05/12')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver meu perfil público' })).toHaveAttribute('href', '/perfil/anasouza')
  })

  it('leads a user without tickets to the easy ones', async () => {
    myTickets([], [])
    renderApp('/meus-chamados')

    expect(await screen.findByRole('link', { name: 'Ver chamados fáceis' })).toHaveAttribute(
      'href',
      '/chamados?difficulty=EASY',
    )
  })

  it('shows the error and tries again', async () => {
    loggedIn()
    server.use(http.get('/api/me/tickets', () => apiError(400, 'VALIDATION_ERROR')))
    renderApp('/meus-chamados')
    const alert = await screen.findByRole('alert')

    myTickets([ticket(14, 'Estorno')], [])
    await userEvent.click(within(alert).getByRole('button', { name: 'Tentar de novo' }))

    expect(await screen.findByRole('link', { name: 'Continuar: Estorno' })).toBeInTheDocument()
  })
})
