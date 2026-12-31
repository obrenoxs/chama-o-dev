import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useParams } from 'react-router'
import { ApiError } from '../../../shared/api/apiError.ts'
import { isGitHubUrl } from '../../../shared/lib/githubUrl.ts'
import { Avatar } from '../../../shared/ui/Avatar.tsx'
import { buttonClass } from '../../../shared/ui/buttonClass.ts'
import { Card } from '../../../shared/ui/Card.tsx'
import { CompletedList } from '../../../shared/ui/CompletedList.tsx'
import { ErrorMessage } from '../../../shared/ui/ErrorMessage.tsx'
import { GitHubIcon } from '../../../shared/ui/icons.tsx'
import { Skeleton } from '../../../shared/ui/Skeleton.tsx'
import { TagPill } from '../../../shared/ui/TagPill.tsx'
import { profileRequest } from '../api.ts'
import type { ProfileResponse } from '../types.ts'

// GitHub logins: anything else (such as "..") would change the API path
const USERNAME = /^[A-Za-z0-9-]{1,39}$/

const LEVELS = [
  { key: 'EASY', one: 'fácil', many: 'fáceis' },
  { key: 'MEDIUM', one: 'médio', many: 'médios' },
  { key: 'HARD', one: 'difícil', many: 'difíceis' },
] as const

export function ProfilePage({ notFound }: { notFound: ReactNode }) {
  const { username = '' } = useParams()
  const valid = USERNAME.test(username)
  const { data, error, refetch } = useQuery({
    queryKey: ['profile', username],
    queryFn: ({ signal }) => profileRequest(username, signal),
    enabled: valid,
  })

  if (!valid || (error instanceof ApiError && error.status === 404)) {
    return notFound
  }
  if (error) {
    return (
      <div className="py-6">
        <ErrorMessage
          title="Não conseguimos carregar o perfil"
          message="Verifique sua conexão e tente de novo"
          onRetry={() => void refetch()}
        />
      </div>
    )
  }
  if (!data) {
    return (
      <div role="status" aria-label="Carregando o perfil" className="flex flex-col gap-3 py-4">
        <Skeleton className="h-32" />
        <Skeleton className="h-24" />
      </div>
    )
  }
  return <Profile profile={data} />
}

function Profile({ profile }: { profile: ProfileResponse }) {
  const { stats, history } = profile
  const displayName = profile.name ?? profile.username
  const numbers = [
    { value: stats.totalCompleted, label: stats.totalCompleted === 1 ? 'concluído' : 'concluídos' },
    ...LEVELS.map((level) => ({
      value: stats.byDifficulty[level.key],
      label: stats.byDifficulty[level.key] === 1 ? level.one : level.many,
    })).filter((number) => number.value > 0),
  ]

  return (
    <div className="flex flex-col gap-4 py-4">
      <Card className="flex flex-wrap items-center gap-5">
        <Avatar name={displayName} src={profile.avatarUrl} size="large" />
        <div className="flex flex-1 flex-col items-start gap-1">
          <h1 className="text-heading font-extrabold">{displayName}</h1>
          <p className="font-mono text-tag text-muted">@{profile.username}</p>
          <a
            href={`https://github.com/${profile.username}`}
            target="_blank"
            rel="noopener noreferrer"
            className={`${buttonClass('secondary')} mt-2`}
          >
            <GitHubIcon />
            Ver no GitHub
          </a>
        </div>
        <ul className="flex gap-6">
          {numbers.map((number) => (
            <li key={number.label}>
              <strong className="block text-heading font-extrabold">{number.value}</strong>
              {number.label}
            </li>
          ))}
        </ul>
      </Card>

      {stats.tags.length > 0 && (
        <Card className="flex flex-col gap-3">
          <h2 className="font-extrabold">Conceitos praticados</h2>
          <ul className="flex flex-wrap gap-1">
            {stats.tags.map((tag) => (
              <li key={tag}>
                <TagPill name={tag} />
              </li>
            ))}
          </ul>
        </Card>
      )}

      <section aria-labelledby="history" className="flex flex-col gap-3">
        <h2 id="history" className="font-extrabold">
          Chamados concluídos
        </h2>
        {history.length === 0 ? (
          <p className="text-muted">Nenhum chamado concluído ainda</p>
        ) : (
          <CompletedList
            items={history.map((ticket) => ({
              id: ticket.ticketId,
              title: ticket.title,
              detail: ticket.type,
              difficulty: ticket.difficulty,
              ciStatus: ticket.ciStatus,
              completedAt: ticket.completedAt,
              action: isGitHubUrl(ticket.solutionUrl) && (
                <a
                  href={ticket.solutionUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label={`Solução: ${ticket.title}`}
                  className="font-bold"
                >
                  Solução ›
                </a>
              ),
            }))}
          />
        )}
      </section>
    </div>
  )
}
