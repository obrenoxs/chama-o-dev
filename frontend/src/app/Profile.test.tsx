import { screen } from '@testing-library/react'
import { http } from 'msw'
import { describe, expect, it } from 'vitest'
import { profileHandler } from '../test/mocks/profile.ts'
import { server } from '../test/mocks/server.ts'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

const notFound = () => screen.findByRole('heading', { name: 'Não encontramos essa página' })

describe('public profile', () => {
  it('shows numbers, concepts and safe links only', async () => {
    server.use(profileHandler)
    renderApp('/perfil/anasouza')

    expect(await screen.findByRole('heading', { level: 1, name: 'Ana Souza' })).toBeInTheDocument()
    expect(screen.getByText('concluídos')).toBeInTheDocument()
    expect(screen.queryByText('difíceis')).not.toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver no GitHub' })).toHaveAttribute('rel', 'noopener noreferrer')
    expect(screen.getByRole('link', { name: 'Solução: Validar CPF no cadastro' })).toHaveAttribute(
      'href',
      'https://github.com/anasouza/validar-cpf',
    )
    // A link that does not point to GitHub is not rendered
    expect(screen.queryByRole('link', { name: 'Solução: Paginação repetida' })).not.toBeInTheDocument()
  })

  it('asks the public route without the token, even when logged in', async () => {
    loggedIn()
    const authorization: (string | null)[] = []
    server.use(
      http.get('/api/profiles/:username', ({ request }) => {
        authorization.push(request.headers.get('Authorization'))
      }),
      profileHandler,
    )
    renderApp('/perfil/anasouza')

    await screen.findByRole('heading', { level: 1, name: 'Ana Souza' })

    expect(authorization).toEqual([null])
  })

  it('shows the 404 page for an unknown user', async () => {
    server.use(profileHandler)
    renderApp('/perfil/ninguem')

    expect(await notFound()).toBeInTheDocument()
  })

  it.each(['%2E%2E', 'a%2Fb', 'x%3Fy'])('does not call the API for the invalid name %s', async (name) => {
    // No handler for profiles: a request would fail the test
    renderApp(`/perfil/${name}`)

    expect(await notFound()).toBeInTheDocument()
  })
})
