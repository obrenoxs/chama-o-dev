import { screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { loggedIn, renderApp } from '../test/renderApp.tsx'

const header = () => within(screen.getByRole('banner'))

describe('home', () => {
  it('invites a visitor to log in or to browse the catalog', async () => {
    renderApp('/')

    expect(await screen.findByRole('link', { name: 'Entrar com GitHub' })).toHaveAttribute(
      'href',
      '/oauth2/authorization/github',
    )
    expect(screen.getByRole('link', { name: 'ver o catálogo sem entrar' })).toHaveAttribute('href', '/chamados')
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Tem um chamado aberto. Chama o Dev.')
    expect(header().getByRole('link', { name: 'Como funciona' })).toBeInTheDocument()
    expect(header().queryByRole('link', { name: 'Entrar' })).not.toBeInTheDocument()
  })

  it('does not ask a logged user to log in', async () => {
    loggedIn()
    renderApp('/')

    expect(await screen.findByRole('link', { name: 'ir para meus chamados' })).toHaveAttribute(
      'href',
      '/meus-chamados',
    )
    expect(screen.queryByRole('link', { name: 'Entrar com GitHub' })).not.toBeInTheDocument()
  })
})

describe('how it works', () => {
  it('shows the three steps and leads to the catalog', async () => {
    renderApp('/como-funciona')

    const steps = await screen.findAllByRole('heading', { level: 2 })
    expect(steps.map((step) => step.textContent)).toEqual(['Escolha', 'Resolva', 'Entregue', 'Bom saber'])
    expect(screen.getByRole('link', { name: 'Ver chamados' })).toHaveAttribute('href', '/chamados')
  })
})
