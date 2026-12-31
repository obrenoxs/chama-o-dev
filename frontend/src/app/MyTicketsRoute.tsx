import { useSession } from '../features/auth/hooks/useSession.ts'
import { MyTicketsPage } from '../features/my-tickets/components/MyTicketsPage.tsx'

// Rendered inside ProtectedRoute, so there is a user
export function MyTicketsRoute() {
  const { user } = useSession()
  return user && <MyTicketsPage username={user.username} />
}
