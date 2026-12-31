import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import logo from '../../../assets/logo-icon.svg'
import type { TicketStatus } from '../../../shared/api/types.ts'
import { ticketCode } from '../../../shared/lib/ticketCode.ts'
import { buttonClass } from '../../../shared/ui/buttonClass.ts'
import { Card } from '../../../shared/ui/Card.tsx'
import { CompletedList } from '../../../shared/ui/CompletedList.tsx'
import { ErrorMessage } from '../../../shared/ui/ErrorMessage.tsx'
import { LevelChip } from '../../../shared/ui/LevelChip.tsx'
import { Skeleton } from '../../../shared/ui/Skeleton.tsx'
import { StatusPage } from '../../../shared/ui/StatusPage.tsx'
import { TypeLabel } from '../../../shared/ui/TypeLabel.tsx'
import { myTicketsRequest } from '../api.ts'

const useMyTickets = (status: TicketStatus) =>
  useQuery({ queryKey: ['my-tickets', status], queryFn: ({ signal }) => myTicketsRequest(status, signal) })

export function MyTicketsPage({ username }: { username: string }) {
  const inProgress = useMyTickets('IN_PROGRESS')
  const completed = useMyTickets('COMPLETED')

  if (inProgress.isError || completed.isError) {
    return (
      <div className="py-6">
        <ErrorMessage
          title="Não conseguimos carregar seus chamados"
          message="Verifique sua conexão e tente de novo"
          onRetry={() => {
            void inProgress.refetch()
            void completed.refetch()
          }}
        />
      </div>
    )
  }

  if (!inProgress.data || !completed.data) {
    return (
      <div role="status" aria-label="Carregando seus chamados" className="grid gap-3 py-4 md:grid-cols-2">
        <Skeleton className="h-32" />
        <Skeleton className="h-32" />
      </div>
    )
  }

  if (inProgress.data.length === 0 && completed.data.length === 0) {
    return (
      <StatusPage
        mark={<img src={logo} alt="" className="size-12" />}
        title="Comece seu primeiro chamado"
        description="Você ainda não iniciou nenhum. Escolha um no catálogo."
        action={
          <Link to="/chamados?difficulty=EASY" className={buttonClass('highlight')}>
            Ver chamados fáceis
          </Link>
        }
      />
    )
  }

  return (
    <div className="flex flex-col gap-5 py-4">
      {/* The link stays under the title: on the right it would fall on the navy circle */}
      <div className="flex flex-col items-start gap-1">
        <h1 className="text-title font-extrabold">Meus chamados</h1>
        <Link to={`/perfil/${username}`} className="text-muted underline">
          Ver meu perfil público
        </Link>
      </div>

      {inProgress.data.length > 0 && (
        <section aria-labelledby="in-progress" className="flex flex-col gap-3">
          <h2 id="in-progress" className="font-extrabold">
            Em andamento
          </h2>
          <ul className="grid gap-3 md:grid-cols-2">
            {inProgress.data.map((ticket, index) => (
              <li key={ticket.ticketId} className="flex">
                <Card className="flex w-full flex-col gap-3">
                  <div className="flex items-center gap-1">
                    <LevelChip difficulty={ticket.difficulty} />
                    <TypeLabel type={ticket.type} />
                    <span className="font-mono text-tag">· {ticketCode(ticket.ticketId)}</span>
                  </div>
                  <h3 className="font-extrabold">{ticket.title}</h3>
                  {/* docs/07: a single highlight, on the most recently started */}
                  <Link
                    to={`/chamados/${String(ticket.ticketId)}`}
                    aria-label={`Continuar: ${ticket.title}`}
                    className={`${buttonClass(index === 0 ? 'highlight' : 'secondary')} mt-auto`}
                  >
                    Continuar
                  </Link>
                </Card>
              </li>
            ))}
          </ul>
        </section>
      )}

      {completed.data.length > 0 && (
        <section aria-labelledby="completed" className="flex flex-col gap-3">
          <h2 id="completed" className="font-extrabold">
            Concluídos
          </h2>
          <CompletedList
            items={completed.data.map((ticket) => ({
              id: ticket.ticketId,
              title: ticket.title,
              difficulty: ticket.difficulty,
              ciStatus: ticket.ciStatus,
              completedAt: ticket.completedAt,
              // The detail page is where the link and the CI badge are updated
              action: (
                <Link
                  to={`/chamados/${String(ticket.ticketId)}`}
                  aria-label={`Ver chamado: ${ticket.title}`}
                  className="font-bold"
                >
                  Ver ›
                </Link>
              ),
            }))}
          />
        </section>
      )}
    </div>
  )
}
