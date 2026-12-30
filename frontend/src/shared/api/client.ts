import { ApiError } from './apiError.ts'

// Provided by the session feature: shared/ does not import from features/
export type AuthAdapter = {
  token: () => Promise<string | null>
  // Called after TOKEN_EXPIRED with the token that was refused
  renew: (staleToken: string | null) => Promise<string | null>
  // The API no longer accepts this session
  reject: () => void
}

type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
  signal?: AbortSignal
  auth?: AuthAdapter
}

let defaultAuth: AuthAdapter | undefined

export function setAuthAdapter(auth: AuthAdapter) {
  defaultAuth = auth
}

export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const url = new URL(`/api${path}`, window.location.origin)
  const auth = options.auth ?? defaultAuth
  // Checked on the normalized path: public routes never receive the token
  const isPrivate = url.pathname === '/api/me' || url.pathname.startsWith('/api/me/')

  if (!isPrivate || !auth) {
    return send<T>(url, options, null)
  }

  const token = await auth.token()
  try {
    return await send<T>(url, options, token)
  } catch (error) {
    if (!isUnauthorized(error)) {
      throw error
    }
    if (error.code !== 'TOKEN_EXPIRED') {
      if (error.code === 'INVALID_TOKEN') {
        auth.reject()
      }
      throw error
    }

    const renewed = await auth.renew(token)
    if (!renewed) {
      throw error
    }
    // One renewal and one repetition, never a loop
    try {
      return await send<T>(url, options, renewed)
    } catch (repeated) {
      if (isUnauthorized(repeated)) {
        auth.reject()
      }
      throw repeated
    }
  }
}

function isUnauthorized(error: unknown): error is ApiError {
  return error instanceof ApiError && error.status === 401
}

async function send<T>(url: URL, options: RequestOptions, token: string | null): Promise<T> {
  const headers = new Headers({ Accept: 'application/json' })
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }
  if (options.body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }

  let response: Response
  try {
    response = await fetch(url, {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? null : JSON.stringify(options.body),
      signal: options.signal ?? null,
      credentials: 'same-origin',
    })
  } catch (error) {
    if (options.signal?.aborted) {
      throw error
    }
    throw new ApiError(0, 'NETWORK_ERROR', 'Network failure', url.pathname)
  }

  if (response.status === 204) {
    return undefined as T
  }

  // A proxy in front of a sleeping API may answer with HTML
  const body: unknown = await response.json().catch(() => undefined)

  if (response.ok && body !== undefined) {
    return body as T
  }

  const error = (body ?? {}) as { code?: unknown; message?: unknown }
  throw new ApiError(
    response.status,
    typeof error.code === 'string' ? error.code : 'UNKNOWN_ERROR',
    typeof error.message === 'string' ? error.message : 'Unexpected response',
    url.pathname,
  )
}
