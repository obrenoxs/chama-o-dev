import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError } from '../../../shared/api/apiError.ts'
import type { TicketDetailResponse, UserTicketResponse } from '../../../shared/api/types.ts'
import { formatElapsed, formatMoment } from '../../../shared/lib/formatMoment.ts'
import { isGitHubUrl } from '../../../shared/lib/githubUrl.ts'
import { ticketCode } from '../../../shared/lib/ticketCode.ts'
import { Button } from '../../../shared/ui/Button.tsx'
import { buttonClass } from '../../../shared/ui/buttonClass.ts'
import { Card } from '../../../shared/ui/Card.tsx'
import { CiBadge } from '../../../shared/ui/CiBadge.tsx'
import { ErrorMessage } from '../../../shared/ui/ErrorMessage.tsx'
import { LevelChip } from '../../../shared/ui/LevelChip.tsx'
import { Skeleton } from '../../../shared/ui/Skeleton.tsx'
import { TagPill } from '../../../shared/ui/TagPill.tsx'
import { TypeLabel } from '../../../shared/ui/TypeLabel.tsx'
import { allMyTicketsRequest, ticketActionRequest, ticketRequest, type TicketAction } from '../api.ts'
import { useCooldown } from '../hooks/useCooldown.ts'
import { describeError } from '../messages.ts'
import { SolutionForm } from './SolutionForm.tsx'
import { Step } from './Step.tsx'

type Props = {
  // null while the app does not know yet who is looking
  audience: 'visitor' | 'member' | null
  // How a visitor gets in: the app knows about the session
  login: ReactNode
  notFound: ReactNode
}

export function TicketDetailPage(props: Props) {
  const { id = '' } = useParams()
  // Becomes part of the API path: only a plain number goes through
  return /^[1-9]\d{0,14}$/.test(id) ? <Detail key={id} id={Number(id)} {...props} /> : props.notFound
}

function Detail({ id, audience, login, notFound }: Props & { id: number }) {
  const queryClient = useQueryClient()
  const detail = useQuery({ queryKey: ['ticket', id], queryFn: ({ signal }) => ticketRequest(id, signal) })
  const mine = useQuery({
    queryKey: ['my-tickets', 'all'],
    queryFn: ({ signal }) => allMyTicketsRequest(signal),
    enabled: audience === 'member',
  })
  // Never retried on its own: the person decides whether to try again
  const action = useMutation({
    mutationFn: (next: TicketAction) => ticketActionRequest(id, next),
    onSuccess: (updated) => {
      queryClient.setQueryData<UserTicketResponse[]>(['my-tickets', 'all'], (list = []) => [
        ...list.filter((ticket) => ticket.ticketId !== updated.ticketId),
        updated,
      ])
    },
    // Also after an error: the state may have changed, or the answer may have been lost
    onSettled: () => {
      for (const key of ['my-tickets', 'catalog', 'profile']) {
        void queryClient.invalidateQueries({ queryKey: [key] })
      }
    },
  })

  const record = audience === 'member' ? mine.data?.find((ticket) => ticket.ticketId === id) : undefined
  // A deactivated ticket is a 404 here, but who started it can still deliver it
  const missing = detail.error instanceof ApiError && detail.error.status === 404
  const failed = (detail.isError && !missing) || (audience === 'member' && mine.isError)
  const waiting = audience === null || detail.isPending || (audience === 'member' && mine.isPending)

  if (failed) {
    return (
      <div className="py-6">
        <ErrorMessage
          title="Não conseguimos carregar o chamado"
          message="Verifique sua conexão e tente de novo"
          onRetry={() => {
            void detail.refetch()
            if (audience === 'member') {
              void mine.refetch()
            }
          }}
        />
      </div>
    )
  }
  if (waiting) {
    return (
      <div role="status" aria-label="Carregando o chamado" className="flex flex-col gap-3 py-4">
        <Skeleton className="h-16" />
        <Skeleton className="h-48" />
      </div>
    )
  }

  const problem = action.error ? describeError(action.error) : undefined
  const banner = problem?.banner && <ErrorMessage {...problem.banner} />
  const shared = {
    fieldError: problem?.field,
    pending: action.isPending,
    run: action.mutateAsync,
  }

  if (record) {
    return <Journey record={record} template={detail.data?.templateRepositoryUrl} banner={banner} {...shared} />
  }
  if (!detail.data) {
    return notFound
  }
  return (
    <Available
      ticket={detail.data}
      banner={banner}
      start={
        audience === 'member' ? (
          <Button
            variant="highlight"
            disabled={action.isPending}
            onClick={() => {
              action.mutate({ kind: 'start' })
            }}
          >
            Iniciar chamado
          </Button>
        ) : (
          login
        )
      }
    />
  )
}

function TemplateLink({ url, children }: { url: string | undefined; children: ReactNode }) {
  return (
    url &&
    isGitHubUrl(url) && (
      <a href={url} target="_blank" rel="noopener noreferrer" className={buttonClass('secondary')}>
        {children}
      </a>
    )
  )
}

const LEVEL_NAMES = { EASY: 'Fácil', MEDIUM: 'Médio', HARD: 'Difícil' }

function Available({ ticket, start, banner }: { ticket: TicketDetailResponse; start: ReactNode; banner: ReactNode }) {
  const steps = [
    'Crie sua cópia do repositório',
    ticket.type === 'BUG' ? 'Leia o ticket e resolva o bug' : 'Leia o ticket e implemente a feature',
    'Entregue o link da sua solução',
  ]
  const facts = [
    ['Nível', LEVEL_NAMES[ticket.difficulty]],
    ['Tipo', ticket.type],
    ['Linguagem', 'Java 25'],
  ]

  return (
    <div className="flex flex-col gap-3 py-4">
      <Link to="/chamados" className="self-start text-muted">
        ‹ Catálogo
      </Link>
      {banner}
      <div className="grid items-start gap-6 md:grid-cols-3">
        <div className="flex flex-col gap-3 md:col-span-2">
          <p className="flex items-center gap-1">
            <LevelChip difficulty={ticket.difficulty} />
            <TypeLabel type={ticket.type} />
            <span className="font-mono text-tag">· {ticketCode(ticket.id)}</span>
          </p>
          <h1 className="text-title font-extrabold">{ticket.title}</h1>
          <p className="text-section">{ticket.shortDescription}</p>
          <h2 className="font-extrabold">Como funciona</h2>
          <ol className="flex flex-col gap-2">
            {steps.map((step, index) => (
              <li key={step} className="flex items-center gap-2">
                <span
                  aria-hidden="true"
                  className="flex size-6 shrink-0 items-center justify-center rounded-full bg-navy text-support font-bold text-cream"
                >
                  {index + 1}
                </span>
                {step}
              </li>
            ))}
          </ol>
          <ul aria-label="Conceitos" className="flex flex-wrap gap-1">
            {ticket.tags.map((tag) => (
              <li key={tag}>
                <TagPill name={tag} />
              </li>
            ))}
          </ul>
        </div>
        <Card className="flex flex-col gap-3">
          {start}
          <TemplateLink url={ticket.templateRepositoryUrl}>Ver repositório modelo</TemplateLink>
          <dl className="flex flex-col gap-1 border-t border-dashed border-dash pt-3">
            {facts.map(([name, value]) => (
              <div key={name} className="flex justify-between gap-3">
                <dt className="text-muted">{name}</dt>
                <dd className="font-bold">{value}</dd>
              </div>
            ))}
          </dl>
        </Card>
      </div>
    </div>
  )
}

type JourneyProps = {
  record: UserTicketResponse
  template: string | undefined
  banner: ReactNode
  fieldError: string | undefined
  pending: boolean
  run: (action: TicketAction) => Promise<unknown>
}

function Journey({ record, template, banner, fieldError, pending, run }: JourneyProps) {
  const done = record.status === 'COMPLETED'
  const [editing, setEditing] = useState(false)
  // docs/05: one badge refresh per minute, counted from the last check
  const cooling = useCooldown(record.ciCheckedAt ? Date.parse(record.ciCheckedAt) + 60_000 : 0)
  // The error is already on screen: the rejection needs no other handling
  const send = (action: TicketAction, then?: () => void) => void run(action).then(then, () => undefined)

  return (
    <div className="flex flex-col gap-4 py-4">
      <div className="flex flex-col gap-2">
        <p className="flex flex-wrap items-center gap-2">
          <LevelChip difficulty={record.difficulty} />
          <TypeLabel type={record.type} />
          <span className="font-mono text-tag">· {ticketCode(record.ticketId)}</span>
          <span
            className={`rounded-full px-2.5 py-1 text-tag font-bold ${done ? 'bg-easy text-on-easy' : 'bg-medium text-on-medium'}`}
          >
            {done ? 'concluído' : 'em andamento'}
          </span>
        </p>
        <h1 className="max-w-2xl text-heading font-extrabold">{record.title}</h1>
        <p className="max-w-2xl text-muted">{record.shortDescription}</p>
      </div>
      {banner}
      <ol className="grid gap-3 md:grid-cols-3">
        <Step number={1} title="Iniciado" state="done">
          <p className="text-muted">Em {formatMoment(record.startedAt)}</p>
        </Step>
        <Step
          number={2}
          title={done ? 'Resolvido' : 'Resolver'}
          state={done ? 'done' : 'current'}
          {...(!done && !fieldError && { focus: 'orange' as const })}
        >
          {!done && (
            <p className="text-muted">
              Crie a cópia, leia o ticket e {record.type === 'BUG' ? 'corrija o bug' : 'implemente a feature'}.
            </p>
          )}
          <TemplateLink url={template}>{done ? 'Repositório modelo' : 'Abrir repositório modelo'}</TemplateLink>
        </Step>
        <Step
          number={3}
          title={done ? 'Entregue' : 'Entregar'}
          state={done ? 'done' : fieldError ? 'current' : 'waiting'}
          {...(done ? { focus: 'green' as const } : fieldError ? { focus: 'orange' as const } : {})}
        >
          {!done ? (
            <SolutionForm
              submitLabel="Entregar solução"
              highlight
              error={fieldError}
              pending={pending}
              onSubmit={(solutionUrl) => {
                send({ kind: 'complete', solutionUrl })
              }}
            />
          ) : (
            <>
              {record.solutionUrl && isGitHubUrl(record.solutionUrl) && (
                <a
                  href={record.solutionUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="font-mono text-support break-all underline"
                >
                  {record.solutionUrl.replace('https://', '')}
                </a>
              )}
              <p className="flex items-center gap-2">
                {record.ciStatus && <CiBadge status={record.ciStatus} />}
                {record.ciCheckedAt && <span className="text-muted">{formatElapsed(record.ciCheckedAt)}</span>}
              </p>
              {editing ? (
                <>
                  <SolutionForm
                    initial={record.solutionUrl ?? ''}
                    submitLabel="Salvar link"
                    error={fieldError}
                    pending={pending}
                    onSubmit={(solutionUrl) => {
                      send({ kind: 'change-solution', solutionUrl }, () => {
                        setEditing(false)
                      })
                    }}
                  />
                  <Button
                    variant="secondary"
                    onClick={() => {
                      setEditing(false)
                    }}
                  >
                    Cancelar
                  </Button>
                </>
              ) : (
                <div className="flex flex-wrap gap-2">
                  <Button
                    variant="secondary"
                    onClick={() => {
                      setEditing(true)
                    }}
                  >
                    Editar link
                  </Button>
                  <Button
                    variant="secondary"
                    disabled={pending || cooling}
                    onClick={() => {
                      send({ kind: 'refresh-ci' })
                    }}
                  >
                    Atualizar selo
                  </Button>
                </div>
              )}
            </>
          )}
        </Step>
      </ol>
    </div>
  )
}
