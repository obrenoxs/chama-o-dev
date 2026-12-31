import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { CHANNEL_NAME } from '../features/auth/session.ts'
import { apiError } from '../test/mocks/handlers.ts'
import { server } from '../test/mocks/server.ts'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

const noContent = () => new HttpResponse(null, { status: 204 })
const dialog = () => screen.getByRole('dialog', { name: 'Excluir sua conta?' })
const confirmButton = () => within(dialog()).getByRole('button', { name: 'Excluir minha conta' })

async function openDialog(typed: string) {
  loggedIn()
  const view = renderApp('/conta')
  await userEvent.click(await screen.findByRole('button', { name: 'Excluir minha conta' }))
  if (typed) {
    await userEvent.type(within(dialog()).getByRole('textbox', { name: 'Seu usuário' }), typed)
  }
  return view
}

// What each call received, in order
function recordCalls(logoutStatus: () => Response = noContent) {
  const calls: unknown[] = []
  server.use(
    http.delete('/api/me', async ({ request }) => {
      calls.push(['delete', await request.json()])
      return noContent()
    }),
    http.post('/api/auth/logout', () => {
      calls.push(['logout'])
      return logoutStatus()
    }),
  )
  return calls
}

describe('account deletion', () => {
  it.each(['', 'ana', 'AnaSouza', 'anasouza '])('stays locked while the typed name is %j', async (typed) => {
    const calls = recordCalls()
    await openDialog(typed)

    expect(confirmButton()).toBeDisabled()
    await userEvent.keyboard('{Enter}')
    expect(calls).toEqual([])
  })

  it('deletes, logs out, tells the other tabs and goes home with a notice', async () => {
    const calls = recordCalls()
    const other = new BroadcastChannel(CHANNEL_NAME)
    const message = new Promise((resolve) => {
      other.onmessage = (event) => {
        resolve(event.data)
      }
    })
    const { session } = await openDialog('anasouza')

    await userEvent.click(confirmButton())

    expect(await screen.findByText('Sua conta foi excluída')).toBeInTheDocument()
    expect(calls).toEqual([['delete', { confirmUsername: 'anasouza' }], ['logout']])
    expect(session.getState().status).toBe('anonymous')
    await expect(message).resolves.toEqual({ type: 'logout' })
    other.close()
  })

  it('ends the local session even if the logout fails, as the account is gone', async () => {
    recordCalls(() => apiError(500, 'INTERNAL_ERROR'))
    const { session } = await openDialog('anasouza')

    await userEvent.click(confirmButton())

    expect(await screen.findByText('Sua conta foi excluída')).toBeInTheDocument()
    expect(session.getState().status).toBe('anonymous')
  })

  it.each([
    [400, 'ACCOUNT_DELETION_NOT_CONFIRMED', 'não confere'],
    [500, 'INTERNAL_ERROR', 'Não conseguimos confirmar a exclusão'],
  ])('keeps the session when the API answers %i %s', async (status, code, text) => {
    server.use(http.delete('/api/me', () => apiError(status, code)))
    const { session } = await openDialog('anasouza')

    await userEvent.click(confirmButton())

    expect(await screen.findByRole('alert')).toHaveTextContent(text)
    expect(session.getState().status).toBe('authenticated')
  })

  it('closes without calling anything on cancel', async () => {
    const calls = recordCalls()
    await openDialog('anasouza')

    await userEvent.click(within(dialog()).getByRole('button', { name: 'Cancelar' }))

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(calls).toEqual([])
  })
})
