import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './apiError.ts'

// Retries only what may work a second time: network failure or 5xx, once
export function shouldRetry(failureCount: number, error: unknown): boolean {
  return failureCount < 1 && error instanceof ApiError && (error.status === 0 || error.status >= 500)
}

export function createQueryClient(): QueryClient {
  return new QueryClient({
    defaultOptions: {
      queries: { retry: shouldRetry },
      mutations: { retry: false },
    },
  })
}
