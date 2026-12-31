import type { QueryClient } from '@tanstack/react-query'
import { ApiError } from '../../shared/api/apiError.ts'
import { setAuthAdapter, type AuthAdapter } from '../../shared/api/client.ts'
import { logoutRequest, meRequest, refreshRequest } from './api.ts'
import type { UserResponse } from './types.ts'

export type SessionState =
  | { status: 'restoring' | 'anonymous' | 'expired' | 'unavailable'; user: null }
  | { status: 'authenticated'; user: UserResponse }

export type SessionEvent = 'logged-out' | 'expired' | 'account-deleted'

const LOCK_NAME = 'chama-o-dev:auth'
export const CHANNEL_NAME = 'chama-o-dev:session'

export type Session = ReturnType<typeof createSession>

/*
 * The session lives outside React (docs/08, section 5). The refresh token rotates and
 * reusing one ends every session of the user, so refresh calls are never concurrent
 * and never retried on their own.
 */
export function createSession(queryClient: QueryClient) {
  let state: SessionState = { status: 'restoring', user: null }
  // Only here: not in React state, storage, URL or logs
  let accessToken: string | null = null
  // Grows when a session ends, so late answers are thrown away
  let generation = 0
  let restoring: Promise<void> | null = null
  let refreshing: Promise<string | null> | null = null
  let queue: Promise<unknown> = Promise.resolve()

  const stateListeners = new Set<() => void>()
  const eventListeners = new Set<(event: SessionEvent) => void>()
  const channel = new BroadcastChannel(CHANNEL_NAME)

  function setState(next: SessionState) {
    state = next
    stateListeners.forEach((listener) => {
      listener()
    })
  }

  function end(event: SessionEvent) {
    generation += 1
    accessToken = null
    queryClient.clear()
    setState({ status: event === 'expired' ? 'expired' : 'anonymous', user: null })
    eventListeners.forEach((listener) => {
      listener(event)
    })
  }

  // One cookie call at a time: in this tab by the queue, across tabs by the Web Locks API
  function exclusive<T>(task: () => Promise<T>): Promise<T> {
    const run = async (): Promise<T> =>
      'locks' in navigator ? await navigator.locks.request(LOCK_NAME, task) : await task()
    const result = queue.then(run)
    queue = result.catch(() => undefined)
    return result
  }

  // Single flight: everyone who asks while a refresh is pending gets the same answer
  function refresh(): Promise<string | null> {
    if (refreshing) {
      return refreshing
    }
    const started = generation
    refreshing = exclusive(async () => {
      // The session may have ended while this call waited for its turn
      if (started !== generation) {
        return null
      }
      const response = await refreshRequest()
      if (started !== generation) {
        return null
      }
      accessToken = response.accessToken
      return accessToken
    }).finally(() => {
      refreshing = null
    })
    return refreshing
  }

  const auth: AuthAdapter = {
    async token() {
      if (refreshing) {
        await refreshing.catch(() => null)
      }
      return accessToken
    },

    async renew(staleToken) {
      if (state.status !== 'authenticated') {
        return null
      }
      // Someone else already renewed while this request was on its way
      if (accessToken && accessToken !== staleToken) {
        return accessToken
      }
      const started = generation
      try {
        return await refresh()
      } catch (error) {
        if (started !== generation) {
          return null
        }
        if (error instanceof ApiError && error.status === 401) {
          end('expired')
          return null
        }
        throw error
      }
    },

    reject() {
      if (state.status === 'authenticated') {
        end('expired')
      }
    },
  }

  async function load() {
    const started = generation
    try {
      if (!(await refresh())) {
        return
      }
      const user = await meRequest(auth)
      if (started === generation) {
        setState({ status: 'authenticated', user })
      }
    } catch (error) {
      if (started !== generation) {
        return
      }
      accessToken = null
      // A visitor has no cookie: that is not an error
      const rejected =
        error instanceof ApiError && (error.status === 401 || error.code === 'USER_NOT_FOUND')
      setState({ status: rejected ? 'anonymous' : 'unavailable', user: null })
    }
  }

  // Runs once, however many times it is called (React strict mode runs effects twice)
  function restore(): Promise<void> {
    restoring ??= load()
    return restoring
  }

  channel.onmessage = () => {
    // Another tab logged out: only local cleanup, the API was already called there
    if (state.status !== 'anonymous') {
      end('logged-out')
    }
  }

  setAuthAdapter(auth)

  return {
    auth,
    restore,

    // Only by user action
    retry: (): Promise<void> => {
      if (state.status === 'unavailable') {
        restoring = null
        setState({ status: 'restoring', user: null })
      }
      return restore()
    },

    // Waits for a pending refresh, which could otherwise write a new cookie after the logout.
    // If the API does not confirm, the session stays and the error reaches the caller.
    logout: (): Promise<void> => {
      return exclusive(async () => {
        await logoutRequest()
        end('logged-out')
        channel.postMessage({ type: 'logout' })
      })
    },

    // The account is gone, so the local session ends even if the logout cannot be confirmed
    accountDeleted: (): Promise<void> => {
      return exclusive(async () => {
        await logoutRequest().catch(() => undefined)
        end('account-deleted')
        channel.postMessage({ type: 'logout' })
      })
    },

    getState: () => state,

    subscribe: (listener: () => void) => {
      stateListeners.add(listener)
      return () => {
        stateListeners.delete(listener)
      }
    },

    onEvent: (listener: (event: SessionEvent) => void) => {
      eventListeners.add(listener)
      return () => {
        eventListeners.delete(listener)
      }
    },

    dispose: () => {
      channel.close()
    },
  }
}
