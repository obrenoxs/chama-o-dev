import type { Difficulty, TicketType } from '../../shared/api/types.ts'

export type PageResponse<T> = {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type CatalogFilters = {
  difficulty: Difficulty
  type: TicketType | null
  // Zero-based, as in the API
  page: number
}
