import { AccountPage } from '../features/account/components/AccountPage.tsx'
import { LogoutButton } from '../features/auth/components/LogoutButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'

// Rendered inside ProtectedRoute, so there is a user
export function AccountRoute() {
  const { user, accountDeleted } = useSession()
  return user && <AccountPage user={user} logout={<LogoutButton />} onDeleted={accountDeleted} />
}
