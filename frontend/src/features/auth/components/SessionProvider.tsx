import { useEffect, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import type { Session } from '../session.ts'
import { SessionContext } from '../sessionContext.ts'

export function SessionProvider({ session, children }: { session: Session; children: ReactNode }) {
  const navigate = useNavigate()

  useEffect(
    () =>
      session.onEvent((event) => {
        void navigate(event === 'expired' ? '/sessao-expirada' : '/', { replace: true })
      }),
    [session, navigate],
  )

  useEffect(() => {
    void session.restore()
  }, [session])

  return <SessionContext value={session}>{children}</SessionContext>
}
