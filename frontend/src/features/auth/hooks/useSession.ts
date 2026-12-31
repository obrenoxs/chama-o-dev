import { use, useSyncExternalStore } from 'react'
import { SessionContext } from '../sessionContext.ts'

export function useSession() {
  const session = use(SessionContext)
  if (!session) {
    throw new Error('useSession needs a SessionProvider')
  }
  const state = useSyncExternalStore(session.subscribe, session.getState)

  return { ...state, logout: session.logout, retry: session.retry, accountDeleted: session.accountDeleted }
}
