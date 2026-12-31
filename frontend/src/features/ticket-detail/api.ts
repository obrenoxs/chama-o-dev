import { apiFetch } from '../../shared/api/client.ts'
import type { TicketDetailResponse, UserTicketResponse } from '../../shared/api/types.ts'

export const ticketRequest = (id: number, signal: AbortSignal) =>
  apiFetch<TicketDetailResponse>(`/tickets/${String(id)}`, { signal })

export const allMyTicketsRequest = (signal: AbortSignal) =>
  apiFetch<UserTicketResponse[]>('/me/tickets', { signal })

export type TicketAction =
  | { kind: 'start' | 'refresh-ci' }
  | { kind: 'complete' | 'change-solution'; solutionUrl: string }

export function ticketActionRequest(id: number, action: TicketAction) {
  const base = `/me/tickets/${String(id)}`
  switch (action.kind) {
    case 'start':
      return apiFetch<UserTicketResponse>(`${base}/start`, { method: 'POST' })
    case 'refresh-ci':
      return apiFetch<UserTicketResponse>(`${base}/ci/refresh`, { method: 'POST' })
    case 'complete':
      return apiFetch<UserTicketResponse>(`${base}/complete`, {
        method: 'POST',
        body: { solutionUrl: action.solutionUrl },
      })
    case 'change-solution':
      return apiFetch<UserTicketResponse>(`${base}/solution`, {
        method: 'PUT',
        body: { solutionUrl: action.solutionUrl },
      })
  }
}
