import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
import { StatusPage } from '../shared/ui/StatusPage.tsx'

// Replaced screen by screen in the next block of the plan
export function ProvisionalPage({ title }: { title: string }) {
  const { status } = useSession()

  return (
    <StatusPage
      title={title}
      description="Estamos montando as telas"
      action={status === 'anonymous' && <LoginButton />}
    />
  )
}
