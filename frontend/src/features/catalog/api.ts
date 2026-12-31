import { apiFetch } from '../../shared/api/client.ts'
import type { TicketSummaryResponse } from '../../shared/api/types.ts'
import type { CatalogFilters, PageResponse } from './types.ts'

const PAGE_SIZE = 10

// A logged user gets only the tickets not started yet (docs/08, section 6)
export function catalogRequest(audience: 'visitor' | 'member', filters: CatalogFilters, signal: AbortSignal) {
  const query = new URLSearchParams({
    difficulty: filters.difficulty,
    page: String(filters.page),
    size: String(PAGE_SIZE),
  })
  if (filters.type) {
    query.set('type', filters.type)
  }
  const path = audience === 'member' ? '/me/tickets/available' : '/tickets'
  return apiFetch<PageResponse<TicketSummaryResponse>>(`${path}?${query.toString()}`, { signal })
}
