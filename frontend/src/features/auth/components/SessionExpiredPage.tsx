import { useLocation } from 'react-router'
import { LockIcon } from '../../../shared/ui/icons.tsx'
import { StatusPage } from '../../../shared/ui/StatusPage.tsx'
import { LoginButton } from './LoginButton.tsx'

export function SessionExpiredPage() {
  // Set by SessionProvider: the page the user was on when the session ended
  const state = useLocation().state as { from?: string } | null

  return (
    <StatusPage
      mark={<LockIcon />}
      title="Sua sessão expirou"
      description="Entre de novo com o GitHub para continuar de onde parou."
      action={<LoginButton returnTo={state?.from ?? '/'} />}
    />
  )
}
