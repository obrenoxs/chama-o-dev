import { useEffect, type ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router'
import type { Session } from '../session.ts'
import { SessionContext } from '../sessionContext.ts'

export function SessionProvider({ session, children }: { session: Session; children: ReactNode }) {
  const navigate = useNavigate()
  const { pathname, search } = useLocation()

  useEffect(
    () =>
      session.onEvent((event) => {
        if (event === 'expired') {
          void navigate('/sessao-expirada', { replace: true, state: { from: pathname + search } })
        } else {
          void navigate('/', { replace: true, state: { accountDeleted: event === 'account-deleted' } })
        }
      }),
    [session, navigate, pathname, search],
  )

  useEffect(() => {
    void session.restore()
  }, [session])

  return <SessionContext value={session}>{children}</SessionContext>
}
