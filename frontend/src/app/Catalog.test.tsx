import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http } from 'msw'
import { describe, expect, it } from 'vitest'
import { apiError } from '../test/mocks/handlers.ts'
import { server } from '../test/mocks/server.ts'
import { ticketPage } from '../test/mocks/tickets.ts'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

const address = () => screen.getByRole('status', { name: 'address' })
const cards = () => screen.findAllByRole('link', { name: /^Ver chamado: / })

// Records what reached each route
function catalog(path: '/api/tickets' | '/api/me/tickets/available') {
  const calls: { query: string; authorization: string | null }[] = []
  server.use(
    http.get(path, ({ request }) => {
      calls.push({ query: new URL(request.url).search, authorization: request.headers.get('Authorization') })
      return ticketPage(request)
    }),
  )
  return calls
}

describe('catalog', () => {
  it('lists the easy tickets to a visitor, without any token', async () => {
    const calls = catalog('/api/tickets')
    renderApp('/chamados')

    expect(await cards()).toHaveLength(10)
    expect(calls).toEqual([{ query: '?difficulty=EASY&page=0&size=10', authorization: null }])
    expect(screen.getByRole('radio', { name: 'Fácil' })).toBeChecked()
  })

  it('lists only the available tickets to a logged user', async () => {
    loggedIn()
    const calls = catalog('/api/me/tickets/available')
    renderApp('/chamados')

    expect(await cards()).toHaveLength(10)
    expect(calls.map((call) => call.authorization)).toEqual(['Bearer secret-token'])
  })

  it('keeps filters and page in the URL, going back to the first page on a new filter', async () => {
    catalog('/api/tickets')
    renderApp('/chamados')
    await cards()

    await userEvent.click(screen.getByRole('button', { name: 'Página 2' }))
    expect(address()).toHaveTextContent('/chamados?difficulty=EASY&page=1')
    expect(await cards()).toHaveLength(2)

    await userEvent.click(screen.getByRole('radio', { name: 'BUG' }))
    expect(address()).toHaveTextContent(/\/chamados\?difficulty=EASY&type=BUG$/)
    expect(await cards()).toHaveLength(6)
  })

  it('never sends the API an invalid value typed in the URL', async () => {
    const calls = catalog('/api/tickets')
    renderApp('/chamados?difficulty=IMPOSSIBLE&type=x&page=-3')

    await cards()

    expect(calls.map((call) => call.query)).toEqual(['?difficulty=EASY&page=0&size=10'])
  })

  it('offers to clear the filters when nothing matches', async () => {
    catalog('/api/tickets')
    renderApp('/chamados?difficulty=MEDIUM&type=BUG')

    expect(await screen.findByRole('heading', { name: 'Nenhum chamado por aqui' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Limpar filtros' }))

    expect(await cards()).toHaveLength(10)
  })

  it('shows the error and tries again', async () => {
    server.use(http.get('/api/tickets', () => apiError(400, 'VALIDATION_ERROR'), { once: true }))
    renderApp('/chamados')
    const alert = await screen.findByRole('alert')

    catalog('/api/tickets')
    await userEvent.click(within(alert).getByRole('button', { name: 'Tentar de novo' }))

    expect(await cards()).toHaveLength(10)
  })
})
