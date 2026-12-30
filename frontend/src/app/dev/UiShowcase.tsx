import { useState, type ReactNode } from 'react'
import type { CiStatus, Difficulty, TicketSummaryResponse } from '../../shared/api/types.ts'
import { Header } from '../../shared/layout/Header.tsx'
import { PageLayout } from '../../shared/layout/PageLayout.tsx'
import { Button } from '../../shared/ui/Button.tsx'
import { Card } from '../../shared/ui/Card.tsx'
import { CiBadge } from '../../shared/ui/CiBadge.tsx'
import { EmptyState } from '../../shared/ui/EmptyState.tsx'
import { ErrorMessage } from '../../shared/ui/ErrorMessage.tsx'
import { Field } from '../../shared/ui/Field.tsx'
import { SearchIcon } from '../../shared/ui/icons.tsx'
import { LevelChip } from '../../shared/ui/LevelChip.tsx'
import { Pagination } from '../../shared/ui/Pagination.tsx'
import { Segmented } from '../../shared/ui/Segmented.tsx'
import { Skeleton } from '../../shared/ui/Skeleton.tsx'
import { TagPill } from '../../shared/ui/TagPill.tsx'
import { TicketCard } from '../../shared/ui/TicketCard.tsx'
import { TypeLabel } from '../../shared/ui/TypeLabel.tsx'

const levels: readonly Difficulty[] = ['EASY', 'MEDIUM', 'HARD']
const statuses: readonly CiStatus[] = ['PASSING', 'FAILING', 'UNAVAILABLE']

const tickets: TicketSummaryResponse[] = [
  { id: 14, title: 'Estorno sem estoque', shortDescription: '', type: 'BUG', difficulty: 'EASY', tags: ['spring-data', 'testes'] },
  { id: 7, title: 'Validar CPF no cadastro', shortDescription: '', type: 'FEATURE', difficulty: 'EASY', tags: ['validation'] },
  { id: 3, title: 'Paginação repetida', shortDescription: '', type: 'BUG', difficulty: 'EASY', tags: ['paginação'] },
]

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-3 py-4">
      <h2 className="text-section font-extrabold">{title}</h2>
      {children}
    </section>
  )
}

// Development only: every base component and state on one page
export default function UiShowcase() {
  const [level, setLevel] = useState<Difficulty>('EASY')
  const [type, setType] = useState<'ALL' | 'BUG' | 'FEATURE'>('ALL')
  const [page, setPage] = useState(0)

  return (
    <PageLayout
      header={
        <Header
          links={[
            { to: '/dev/ui', label: 'Catálogo' },
            { to: '/como-funciona', label: 'Como funciona' },
          ]}
        />
      }
    >
      <h1 className="text-heading font-extrabold">Componentes</h1>
      <Section title="Botões">
        <div className="flex flex-wrap gap-2">
          <Button>Primário</Button>
          <Button variant="highlight">Destaque</Button>
          <Button variant="secondary">Secundário</Button>
          <Button variant="secondary" disabled>
            Desativado
          </Button>
        </div>
      </Section>
      <Section title="Chips, selos e tags">
        <div className="flex flex-wrap items-center gap-2">
          {levels.map((item) => (
            <LevelChip key={item} difficulty={item} />
          ))}
          {statuses.map((item) => (
            <CiBadge key={item} status={item} />
          ))}
          <TypeLabel type="BUG" />
          <TagPill name="spring-data" />
        </div>
      </Section>
      <Section title="Filtros">
        <div className="flex flex-wrap gap-3">
          <Segmented
            legend="Nível"
            value={level}
            onChange={setLevel}
            options={[
              { value: 'EASY', label: 'Fácil' },
              { value: 'MEDIUM', label: 'Médio' },
              { value: 'HARD', label: 'Difícil' },
            ]}
          />
          <Segmented
            legend="Tipo"
            tone="soft"
            value={type}
            onChange={setType}
            options={[
              { value: 'ALL', label: 'Todos' },
              { value: 'BUG', label: 'BUG' },
              { value: 'FEATURE', label: 'FEATURE' },
            ]}
          />
        </div>
      </Section>
      <Section title="Campo">
        <Card className="flex flex-col gap-3">
          <Field label="Link da solução" placeholder="github.com/voce/solucao" />
          <Field label="Link com erro" defaultValue="github.com/voce" error="Confira o link e tente de novo" />
        </Card>
      </Section>
      <Section title="Ticket">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          {tickets.map((ticket) => (
            <TicketCard key={ticket.id} ticket={ticket} />
          ))}
        </div>
        <Pagination page={page} totalPages={3} onChange={setPage} />
      </Section>
      <Section title="Carregando">
        <Skeleton className="h-32" />
      </Section>
      <Section title="Erro">
        <ErrorMessage
          title="O GitHub não respondeu"
          message="Não deu para verificar o repositório agora. Tente de novo em instantes."
          onRetry={() => undefined}
        />
      </Section>
      <Section title="Vazio">
        <EmptyState
          icon={<SearchIcon />}
          title="Nenhum chamado por aqui"
          description="Não há chamados com esses filtros. Tente outro nível ou tipo."
          action={<Button variant="secondary">Limpar filtros</Button>}
        />
      </Section>
    </PageLayout>
  )
}
