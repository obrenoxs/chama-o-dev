import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '../test/mocks/server.ts'
import { ticketPage } from '../test/mocks/tickets.ts'
import { renderApp } from '../test/renderApp.tsx'

describe('page changes', () => {
  it('names the tab and moves the focus to the new content', async () => {
    server.use(http.get('/api/tickets', ({ request }) => ticketPage(request)))
    renderApp('/como-funciona')
    expect(document.title).toBe('Como funciona · Chama o Dev')
    expect(screen.getByRole('main')).not.toHaveFocus()

    await userEvent.click(screen.getByRole('link', { name: 'Ver chamados' }))

    await waitFor(() => {
      expect(screen.getByRole('main')).toHaveFocus()
    })
    expect(document.title).toBe('Catálogo · Chama o Dev')
  })

  it('offers to skip the menu as the first stop of the keyboard', async () => {
    renderApp('/como-funciona')

    await userEvent.tab()

    const skip = screen.getByRole('link', { name: 'Pular para o conteúdo' })
    expect(skip).toHaveFocus()
    expect(skip).toHaveAttribute('href', `#${screen.getByRole('main').id}`)
  })
})
