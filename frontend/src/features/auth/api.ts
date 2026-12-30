import { apiFetch, type AuthAdapter } from '../../shared/api/client.ts'
import type { RefreshResponse, UserResponse } from './types.ts'

// Both depend only on the HttpOnly cookie, which JavaScript never sees
export const refreshRequest = () => apiFetch<RefreshResponse>('/auth/refresh', { method: 'POST' })

export const logoutRequest = () => apiFetch<undefined>('/auth/logout', { method: 'POST' })

export const meRequest = (auth: AuthAdapter) => apiFetch<UserResponse>('/me', { auth })
