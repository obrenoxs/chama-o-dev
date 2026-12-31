import { apiFetch } from '../../shared/api/client.ts'
import type { ProfileResponse } from './types.ts'

// The caller validates the username: it becomes part of the path
export const profileRequest = (username: string, signal: AbortSignal) =>
  apiFetch<ProfileResponse>(`/profiles/${username}`, { signal })
