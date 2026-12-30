import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { Header } from '../layout/Header.tsx'
import { Button } from './Button.tsx'
import { CiBadge } from './CiBadge.tsx'
import { ErrorMessage } from './ErrorMessage.tsx'
import { Field } from './Field.tsx'
import { LevelChip } from './LevelChip.tsx'
import { Pagination } from './Pagination.tsx'
import { Segmented } from './Segmented.tsx'
import { TicketCard } from './TicketCard.tsx'

const ticket = {
  id: 14,
  title: 'Estorno sem estoque',
  shortDescription: 'Descrição',
  type: 'BUG',
  difficulty: 'EASY',
  tags: ['testes'],
} as const

describe('Button', () => {
  it('does not submit a form unless asked to', () => {
    render(<Button>Sair</Button>)

    expect(screen.getByRole('button', { name: 'Sair' })).toHaveAttribute('type', 'button')
  })

  it('is primary by default, so a highlight is always a choice', () => {
    render(<Button>Sair</Button>)

    expect(screen.getByRole('button')).not.toHaveClass('bg-orange')
  })

  it('ignores clicks while disabled', async () => {
    const onClick = vi.fn()
    render(
      <Button disabled onClick={onClick}>
        Atualizar selo
      </Button>,
    )

    await userEvent.click(screen.getByRole('button'))

    expect(onClick).not.toHaveBeenCalled()
  })
})

describe('chips', () => {
  it('write level and CI state as text, not only as color', () => {
    render(
      <>
        <LevelChip difficulty="HARD" />
        <CiBadge status="UNAVAILABLE" />
      </>,
    )

    expect(screen.getByText('difícil')).toBeInTheDocument()
    expect(screen.getByText('CI indisponível')).toBeInTheDocument()
  })
})

describe('Field', () => {
  it('has a label and no error by default', () => {
    render(<Field label="Link da solução" />)

    expect(screen.getByRole('textbox', { name: 'Link da solução' })).not.toBeInvalid()
  })

  it('ties the error message to the input', () => {
    render(<Field label="Link da solução" error="Confira o link" />)

    const input = screen.getByRole('textbox')
    expect(input).toBeInvalid()
    expect(input).toHaveAccessibleDescription('Confira o link')
  })
})

describe('Segmented', () => {
  it('selects by click and by keyboard', async () => {
    const onChange = vi.fn()
    render(
      <Segmented
        legend="Nível"
        value="EASY"
        onChange={onChange}
        options={[
          { value: 'EASY', label: 'Fácil' },
          { value: 'MEDIUM', label: 'Médio' },
        ]}
      />,
    )
    expect(screen.getByRole('radio', { name: 'Fácil' })).toBeChecked()

    await userEvent.tab()
    await userEvent.keyboard('{ArrowRight}')

    expect(onChange).toHaveBeenCalledWith('MEDIUM')
  })
})

describe('Pagination', () => {
  it('marks the current page and blocks going before the first', async () => {
    const onChange = vi.fn()
    render(<Pagination page={0} totalPages={3} onChange={onChange} />)

    expect(screen.getByRole('button', { name: 'Página 1' })).toHaveAttribute('aria-current', 'page')
    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeDisabled()
    await userEvent.click(screen.getByRole('button', { name: 'Próxima página' }))
    expect(onChange).toHaveBeenCalledWith(1)
  })

  it('is hidden when there is a single page', () => {
    const { container } = render(<Pagination page={0} totalPages={1} onChange={vi.fn()} />)

    expect(container).toBeEmptyDOMElement()
  })
})

describe('ErrorMessage', () => {
  it('announces itself and offers a retry only when there is one', async () => {
    const onRetry = vi.fn()
    const { rerender } = render(<ErrorMessage title="Falhou" message="Tente de novo" />)
    expect(screen.getByRole('alert')).toHaveTextContent('Tente de novo')
    expect(screen.queryByRole('button')).not.toBeInTheDocument()

    rerender(<ErrorMessage title="Falhou" message="Tente de novo" onRetry={onRetry} />)
    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }))

    expect(onRetry).toHaveBeenCalledOnce()
  })
})

describe('TicketCard', () => {
  it('links to the ticket with a name that says which one', () => {
    render(
      <MemoryRouter>
        <TicketCard ticket={{ ...ticket, tags: [...ticket.tags] }} />
      </MemoryRouter>,
    )

    expect(screen.getByRole('link', { name: 'Ver chamado: Estorno sem estoque' })).toHaveAttribute(
      'href',
      '/chamados/14',
    )
    expect(screen.getByText('#014')).toBeInTheDocument()
  })

  it('renders text from the API as text, never as HTML', () => {
    const { container } = render(
      <MemoryRouter>
        <TicketCard ticket={{ ...ticket, title: '<img src=x onerror=alert(1)>', tags: [] }} />
      </MemoryRouter>,
    )

    expect(container.querySelector('img')).toBeNull()
  })
})

describe('Header', () => {
  it('marks the current section', () => {
    render(
      <MemoryRouter initialEntries={['/chamados']}>
        <Header links={[{ to: '/chamados', label: 'Catálogo' }]} />
      </MemoryRouter>,
    )

    expect(screen.getByRole('link', { name: 'Catálogo' })).toHaveAttribute('aria-current', 'page')
  })
})
