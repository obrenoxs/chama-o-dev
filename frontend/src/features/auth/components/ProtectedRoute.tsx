import type { ReactNode } from 'react'
import { LockIcon } from '../../../shared/ui/icons.tsx'
import { StatusPage } from '../../../shared/ui/StatusPage.tsx'
import { useSession } from '../hooks/useSession.ts'
import { LoginButton } from './LoginButton.tsx'
import { SessionLoading, SessionUnavailable } from './SessionGate.tsx'

/*
 * Only hides the screen: what protects the data is the API. The visitor stays on the
 * same address and is not sent to GitHub without asking.
 */
export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { status, retry } = useSession()

  if (status === 'authenticated') {
    return children
  }
  if (status === 'restoring') {
    return <SessionLoading />
  }
  if (status === 'unavailable') {
    return <SessionUnavailable onRetry={() => void retry()} />
  }
  return (
    <StatusPage
      mark={<LockIcon />}
      title="Entre para continuar"
      description="Essa página é da sua conta. Entre com o GitHub para ver."
      action={<LoginButton />}
    />
  )
}
