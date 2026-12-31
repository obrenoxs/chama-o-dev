import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
import { TicketDetailPage } from '../features/ticket-detail/components/TicketDetailPage.tsx'
import { NotFoundPage } from './NotFoundPage.tsx'

export function TicketDetailRoute() {
  const { status } = useSession()
  const audience = status === 'restoring' ? null : status === 'authenticated' ? 'member' : 'visitor'
  return <TicketDetailPage audience={audience} login={<LoginButton />} notFound={<NotFoundPage />} />
}
