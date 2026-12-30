import { useEffect, useRef } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { StatusPage } from '../../../shared/ui/StatusPage.tsx'
import { useSession } from '../hooks/useSession.ts'
import { peekReturnPath, takeReturnPath } from '../returnPath.ts'
import { LoginButton } from './LoginButton.tsx'
import { SessionLoading, SessionUnavailable } from './SessionGate.tsx'

/*
 * Where the API sends the browser after GitHub. It does not refresh on its own: the
 * restoration started by SessionProvider is the one refresh of this page load.
 */
export function AuthCallbackPage() {
  const { status, retry } = useSession()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const loginFailed = params.get('error') === 'login_failed'
  // The stored path is erased on first use; strict mode would ask for it twice
  const target = useRef<string | null>(null)

  useEffect(() => {
    if (!loginFailed && status === 'authenticated') {
      target.current ??= takeReturnPath() ?? '/'
      void navigate(target.current, { replace: true })
    }
  }, [loginFailed, status, navigate])

  if (!loginFailed && status === 'unavailable') {
    return <SessionUnavailable onRetry={() => void retry()} />
  }
  if (!loginFailed && (status === 'restoring' || status === 'authenticated')) {
    return <SessionLoading />
  }
  return (
    <StatusPage
      title="Não deu para entrar"
      description="O login com o GitHub não foi concluído. Tente de novo."
      action={<LoginButton returnTo={peekReturnPath() ?? '/'} />}
    />
  )
}
