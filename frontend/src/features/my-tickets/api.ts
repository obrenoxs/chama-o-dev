import { apiFetch } from '../../shared/api/client.ts'
import type { TicketStatus, UserTicketResponse } from '../../shared/api/types.ts'

export const myTicketsRequest = (status: TicketStatus, signal: AbortSignal) =>
  apiFetch<UserTicketResponse[]>(`/me/tickets?status=${status}`, { signal })
