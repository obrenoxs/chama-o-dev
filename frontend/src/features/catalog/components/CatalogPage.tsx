import { useQuery } from '@tanstack/react-query'
import { Button } from '../../../shared/ui/Button.tsx'
import { EmptyState } from '../../../shared/ui/EmptyState.tsx'
import { ErrorMessage } from '../../../shared/ui/ErrorMessage.tsx'
import { SearchIcon } from '../../../shared/ui/icons.tsx'
import { Pagination } from '../../../shared/ui/Pagination.tsx'
import { Segmented } from '../../../shared/ui/Segmented.tsx'
import { Skeleton } from '../../../shared/ui/Skeleton.tsx'
import { TicketCard } from '../../../shared/ui/TicketCard.tsx'
import { catalogRequest } from '../api.ts'
import { useCatalogFilters } from '../hooks/useCatalogFilters.ts'

const DIFFICULTIES = [
  { value: 'EASY', label: 'Fácil' },
  { value: 'MEDIUM', label: 'Médio' },
  { value: 'HARD', label: 'Difícil' },
] as const

const TYPES = [
  { value: 'ALL', label: 'Todos' },
  { value: 'BUG', label: 'BUG' },
  { value: 'FEATURE', label: 'FEATURE' },
] as const

// null while the app does not know yet who is looking
export function CatalogPage({ audience }: { audience: 'visitor' | 'member' | null }) {
  const { filters, change } = useCatalogFilters()
  const { data, isError, refetch } = useQuery({
    queryKey: ['catalog', audience, filters],
    queryFn: ({ signal }) => catalogRequest(audience ?? 'visitor', filters, signal),
    enabled: audience !== null,
  })

  return (
    <div className="flex flex-1 flex-col gap-4 py-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-title font-extrabold">Escolha seu chamado</h1>
          <p className="text-muted">Cada card é um repositório pronto para resolver.</p>
        </div>
        <Segmented
          legend="Nível"
          options={DIFFICULTIES}
          value={filters.difficulty}
          onChange={(difficulty) => {
            change({ difficulty })
          }}
        />
      </div>
      <div>
        <Segmented
          legend="Tipo"
          tone="soft"
          options={TYPES}
          value={filters.type ?? 'ALL'}
          onChange={(type) => {
            change({ type: type === 'ALL' ? null : type })
          }}
        />
      </div>

      {isError ? (
        <ErrorMessage
          title="Não conseguimos carregar os chamados"
          message="Verifique sua conexão e tente de novo"
          onRetry={() => void refetch()}
        />
      ) : !data ? (
        <div role="status" aria-label="Carregando chamados" className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton className="h-44" />
          <Skeleton className="h-44" />
          <Skeleton className="h-44" />
        </div>
      ) : data.content.length === 0 ? (
        <EmptyState
          icon={<SearchIcon />}
          title="Nenhum chamado por aqui"
          description="Não há chamados com esses filtros. Tente outro nível ou tipo."
          action={
            <Button
              variant="secondary"
              onClick={() => {
                change({ difficulty: 'EASY', type: null })
              }}
            >
              Limpar filtros
            </Button>
          }
        />
      ) : (
        <>
          <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {data.content.map((ticket) => (
              <li key={ticket.id}>
                <TicketCard ticket={ticket} />
              </li>
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onChange={(page) => {
              change({ page })
            }}
          />
        </>
      )}
    </div>
  )
}
