import { apiFetch } from '../../shared/api/client.ts'

export const deleteAccountRequest = (confirmUsername: string) =>
  apiFetch<undefined>('/me', { method: 'DELETE', body: { confirmUsername } })
