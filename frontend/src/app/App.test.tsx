import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http } from 'msw'
import { afterEach, describe, expect, it } from 'vitest'
import { RETURN_PATH_KEY } from '../features/auth/returnPath.ts'
import { apiError } from '../test/mocks/handlers.ts'
import { server } from '../test/mocks/server.ts'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

const address = () => screen.getByRole('status', { name: 'address' })
const loginLink = () => screen.getByRole('link', { name: 'Entrar com GitHub' })
const heading = (name: string) => screen.findByRole('heading', { level: 1, name })

// jsdom cannot leave the page: keep the click handlers, cancel only the navigation
const stay = (event: Event) => {
  event.preventDefault()
}
async function clickLogin() {
  document.addEventListener('click', stay, true)
  await userEvent.click(loginLink())
}

afterEach(() => {
  document.removeEventListener('click', stay, true)
  sessionStorage.clear()
})

describe('protected route', () => {
  it('hides the page from a visitor and remembers only the path to return to', async () => {
    renderApp('/meus-chamados?status=COMPLETED')

    expect(await heading('Entre para continuar')).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Comece seu primeiro chamado' })).not.toBeInTheDocument()
    expect(loginLink()).toHaveAttribute('href', '/oauth2/authorization/github')

    await clickLogin()

    expect(sessionStorage).toHaveLength(1)
    expect(sessionStorage.getItem(RETURN_PATH_KEY)).toBe('/meus-chamados?status=COMPLETED')
    expect(localStorage).toHaveLength(0)
  })

  it('shows the page to a logged user', async () => {
    loggedIn()
    renderApp('/meus-chamados')

    expect(await heading('Comece seu primeiro chamado')).toBeInTheDocument()
  })

  it('offers a retry when the API cannot be reached', async () => {
    server.use(http.post('/api/auth/refresh', () => apiError(503, 'GITHUB_UNAVAILABLE')))
    renderApp('/conta')

    await screen.findByRole('alert')
    loggedIn()
    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }))

    expect(await heading('Minha conta')).toBeInTheDocument()
  })
})

describe('login callback', () => {
  it('goes back to where the user was and erases the stored path', async () => {
    sessionStorage.setItem(RETURN_PATH_KEY, '/meus-chamados')
    loggedIn()

    renderApp('/auth/callback')

    expect(await heading('Comece seu primeiro chamado')).toBeInTheDocument()
    expect(address()).toHaveTextContent('/meus-chamados')
    expect(sessionStorage).toHaveLength(0)
  })

  it.each(['//evil.example', '/\\evil.example', 'https://evil.example', null])(
    'goes home when the stored value is %j',
    async (stored) => {
      if (stored) {
        sessionStorage.setItem(RETURN_PATH_KEY, stored)
      }
      loggedIn()

      renderApp('/auth/callback')

      expect(await heading('Tem um chamado aberto. Chama o Dev.')).toBeInTheDocument()
      expect(address()).toHaveTextContent(/^\/$/)
      expect(sessionStorage).toHaveLength(0)
    },
  )

  it('explains a failed login and keeps the path for the next try', async () => {
    sessionStorage.setItem(RETURN_PATH_KEY, '/conta')

    renderApp('/auth/callback?error=login_failed')

    expect(await heading('Não deu para entrar')).toBeInTheDocument()
    await clickLogin()
    expect(sessionStorage.getItem(RETURN_PATH_KEY)).toBe('/conta')
  })

  it('does not treat a callback without cookie as a success', async () => {
    renderApp('/auth/callback')

    expect(await heading('Não deu para entrar')).toBeInTheDocument()
  })
})

describe('header of a logged user', () => {
  it('has the sections of the prototype and the way to the account', async () => {
    loggedIn()
    renderApp('/')

    const account = await screen.findByRole('link', { name: 'Minha conta (anasouza)' })

    expect(account).toHaveAttribute('href', '/conta')
    expect(account).toHaveTextContent('AS')
    expect(screen.getByRole('link', { name: 'Meus chamados' })).toBeInTheDocument()
  })
})

describe('end of session', () => {
  it('logs out and goes home', async () => {
    loggedIn()
    renderApp('/conta')
    await heading('Minha conta')

    await userEvent.click(screen.getByRole('button', { name: 'Sair' }))

    expect(await heading('Tem um chamado aberto. Chama o Dev.')).toBeInTheDocument()
    expect(address()).toHaveTextContent(/^\/$/)
  })

  it('stays logged in and says so when the logout fails', async () => {
    loggedIn()
    server.use(http.post('/api/auth/logout', () => apiError(500, 'INTERNAL_ERROR')))
    renderApp('/conta')
    await heading('Minha conta')

    await userEvent.click(screen.getByRole('button', { name: 'Sair' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Não conseguimos sair')
    expect(screen.getByRole('heading', { name: 'Minha conta' })).toBeInTheDocument()
  })

  it('shows the expired screen and returns to the same place after a new login', async () => {
    loggedIn()
    const { session } = renderApp('/conta')
    await heading('Minha conta')

    session.auth.reject()

    expect(await heading('Sua sessão expirou')).toBeInTheDocument()
    await clickLogin()
    expect(sessionStorage.getItem(RETURN_PATH_KEY)).toBe('/conta')
  })
})

describe('unknown address', () => {
  it('shows the 404 screen', async () => {
    renderApp('/nao-existe')

    expect(await heading('Não encontramos essa página')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver o catálogo' })).toHaveAttribute('href', '/chamados')
  })
})
