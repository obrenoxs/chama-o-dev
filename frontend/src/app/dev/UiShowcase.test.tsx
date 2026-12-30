import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { App } from '../App.tsx'

describe('/dev/ui', () => {
  it('is available in development', async () => {
    render(
      <MemoryRouter initialEntries={['/dev/ui']}>
        <App />
      </MemoryRouter>,
    )

    expect(await screen.findByRole('heading', { level: 1, name: 'Componentes' })).toBeInTheDocument()
  })
})
