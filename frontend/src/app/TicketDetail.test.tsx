import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import type { UserTicketResponse } from '../shared/api/types.ts'
import { detailHandler } from '../test/mocks/detail.ts'
import { apiError } from '../test/mocks/handlers.ts'
import { server } from '../test/mocks/server.ts'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

const started: UserTicketResponse = {
  ticketId: 1,
  title: 'Estorno sem estoque 1',
  shortDescription: 'Chamado de exemplo',
  type: 'BUG',
  difficulty: 'EASY',
  tags: [],
  status: 'IN_PROGRESS',
  startedAt: '2026-12-01T12:00:00Z',
  completedAt: null,
  solutionUrl: null,
  ciStatus: null,
  ciCheckedAt: null,
}

const completed = (ciCheckedAt = '2026-12-05T12:00:00Z'): UserTicketResponse => ({
  ...started,
  status: 'COMPLETED',
  completedAt: '2026-12-05T12:00:00Z',
  solutionUrl: 'https://github.com/anasouza/solucao',
  ciStatus: 'FAILING',
  ciCheckedAt,
})

// A logged user whose list of tickets the test controls
function member(...tickets: UserTicketResponse[]) {
  loggedIn()
  const state = { tickets }
  server.use(detailHandler, http.get('/api/me/tickets', () => HttpResponse.json(state.tickets)))
  return state
}

const button = (name: string) => screen.findByRole('button', { name })
const link = () => screen.findByRole('textbox', { name: 'Link da sua solução' })

async function deliver(url: string) {
  await userEvent.type(await link(), url)
  await userEvent.click(await button('Entregar solução'))
}

describe('ticket detail for a visitor', () => {
  it('invites to log in and never calls the private routes', async () => {
    server.use(detailHandler)
    renderApp('/chamados/1')

    expect(await screen.findByRole('link', { name: 'Entrar com GitHub' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver repositório modelo' })).toHaveAttribute('rel', 'noopener noreferrer')
    expect(screen.queryByRole('button', { name: 'Iniciar chamado' })).not.toBeInTheDocument()
  })

  it('does not render a template link that leaves GitHub', async () => {
    server.use(
      http.get('/api/tickets/1', () =>
        HttpResponse.json({ ...started, id: 1, templateRepositoryUrl: 'javascript:alert(1)' }),
      ),
    )
    renderApp('/chamados/1')

    await screen.findByRole('heading', { level: 1 })
    expect(screen.queryByRole('link', { name: 'Ver repositório modelo' })).not.toBeInTheDocument()
  })

  it.each(['999', '0', 'abc', '1%2F..'])('shows the 404 page for the ticket %s', async (id) => {
    server.use(detailHandler)
    renderApp(`/chamados/${id}`)

    expect(await screen.findByRole('heading', { name: 'Não encontramos essa página' })).toBeInTheDocument()
  })
})

describe('ticket actions', () => {
  it('starts a ticket once, however many clicks', async () => {
    const state = member()
    let calls = 0
    server.use(
      http.post('/api/me/tickets/1/start', () => {
        calls += 1
        state.tickets = [started]
        return HttpResponse.json(started, { status: 201 })
      }),
    )
    renderApp('/chamados/1')

    await userEvent.dblClick(await button('Iniciar chamado'))

    expect(await button('Entregar solução')).toBeInTheDocument()
    expect(calls).toBe(1)
  })

  it('keeps the typed link and explains what is wrong with it', async () => {
    member(started)
    server.use(http.post('/api/me/tickets/1/complete', () => apiError(422, 'INVALID_REPOSITORY_URL')))
    renderApp('/chamados/1')

    await deliver('https://github.com/anasouza/x/tree/main')

    expect(await screen.findByRole('alert')).toHaveTextContent('não parece um repositório')
    expect(await link()).toHaveValue('https://github.com/anasouza/x/tree/main')
  })

  it('delivers the solution and shows the CI badge', async () => {
    const state = member(started)
    const bodies: unknown[] = []
    server.use(
      http.post('/api/me/tickets/1/complete', async ({ request }) => {
        bodies.push(await request.json())
        state.tickets = [completed()]
        return HttpResponse.json(completed())
      }),
    )
    renderApp('/chamados/1')

    await deliver('  https://github.com/anasouza/solucao ')

    expect(await screen.findByText('CI falhando')).toBeInTheDocument()
    expect(bodies).toEqual([{ solutionUrl: 'https://github.com/anasouza/solucao' }])
  })

  it('says when GitHub does not answer', async () => {
    member(started)
    server.use(http.post('/api/me/tickets/1/complete', () => apiError(503, 'GITHUB_UNAVAILABLE')))
    renderApp('/chamados/1')

    await deliver('https://github.com/anasouza/solucao')

    expect(await screen.findByRole('alert')).toHaveTextContent('O GitHub não respondeu')
  })

  it('does not blame the connection when the server fails', async () => {
    member(started)
    server.use(http.post('/api/me/tickets/1/complete', () => apiError(500, 'INTERNAL_ERROR')))
    renderApp('/chamados/1')

    await deliver('https://github.com/anasouza/solucao')

    expect(await screen.findByRole('alert')).toHaveTextContent('O servidor encontrou um erro')
  })

  it('refreshes the screen when the ticket was already delivered elsewhere', async () => {
    const state = member(started)
    server.use(
      http.post('/api/me/tickets/1/complete', () => {
        state.tickets = [completed()]
        return apiError(409, 'TICKET_NOT_IN_PROGRESS')
      }),
    )
    renderApp('/chamados/1')

    await deliver('https://github.com/anasouza/solucao')

    expect(await button('Editar link')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('O estado deste chamado mudou')
  })

  it('changes the link of a delivered ticket', async () => {
    const state = member(completed())
    server.use(
      http.put('/api/me/tickets/1/solution', () => {
        state.tickets = [{ ...completed(), solutionUrl: 'https://github.com/anasouza/nova' }]
        return HttpResponse.json(state.tickets[0])
      }),
    )
    renderApp('/chamados/1')

    await userEvent.click(await button('Editar link'))
    await userEvent.clear(await link())
    await userEvent.type(await link(), 'https://github.com/anasouza/nova')
    await userEvent.click(await button('Salvar link'))

    expect(await screen.findByRole('link', { name: 'github.com/anasouza/nova' })).toBeInTheDocument()
    expect(await button('Editar link')).toBeInTheDocument()
  })

  it('only offers to refresh the badge a minute after the last check', async () => {
    member(completed(new Date().toISOString()))
    renderApp('/chamados/1')

    expect(await button('Atualizar selo')).toBeDisabled()
  })

  it('refreshes an old badge', async () => {
    const state = member(completed())
    server.use(
      http.post('/api/me/tickets/1/ci/refresh', () => {
        state.tickets = [{ ...completed(new Date().toISOString()), ciStatus: 'PASSING' }]
        return HttpResponse.json(state.tickets[0])
      }),
    )
    renderApp('/chamados/1')

    const refresh = await button('Atualizar selo')
    await expect.poll(() => (refresh as HTMLButtonElement).disabled).toBe(false)
    await userEvent.click(refresh)

    expect(await screen.findByText('CI passando')).toBeInTheDocument()
  })

  it('still lets a deactivated ticket be delivered, without the template', async () => {
    member({ ...started, ticketId: 999 })
    renderApp('/chamados/999')

    expect(await button('Entregar solução')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Abrir repositório modelo' })).not.toBeInTheDocument()
  })
})
