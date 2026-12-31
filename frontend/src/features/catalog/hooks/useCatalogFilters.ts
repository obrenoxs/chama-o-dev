import { useSearchParams } from 'react-router'
import type { CatalogFilters } from '../types.ts'

// The URL is the state. Anything unexpected falls back to the default, so the API never gets it
function read(params: URLSearchParams): CatalogFilters {
  const difficulty = params.get('difficulty')
  const type = params.get('type')
  const page = params.get('page') ?? ''
  return {
    difficulty: difficulty === 'MEDIUM' || difficulty === 'HARD' ? difficulty : 'EASY',
    type: type === 'BUG' || type === 'FEATURE' ? type : null,
    page: /^\d{1,4}$/.test(page) ? Number(page) : 0,
  }
}

export function useCatalogFilters() {
  const [params, setParams] = useSearchParams()
  const filters = read(params)

  // Changing a filter goes back to the first page
  const change = (next: Partial<CatalogFilters>) => {
    const { difficulty, type, page } = { ...filters, page: 0, ...next }
    setParams({
      difficulty,
      ...(type && { type }),
      ...(page > 0 && { page: String(page) }),
    })
  }

  return { filters, change }
}
