import type { ReactNode } from 'react'
import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
import { StatusPage } from '../shared/ui/StatusPage.tsx'

// Replaced screen by screen in the next block of the plan
export function ProvisionalPage({ title, action }: { title: string; action?: ReactNode }) {
  const { status } = useSession()

  return (
    <StatusPage
      title={title}
      description="Estamos montando as telas"
      action={action ?? (status === 'anonymous' && <LoginButton />)}
    />
  )
}
