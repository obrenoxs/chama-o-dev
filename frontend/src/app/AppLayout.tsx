import { Link, Outlet } from 'react-router'
import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
import { Avatar } from '../shared/ui/Avatar.tsx'
import { Header } from '../shared/layout/Header.tsx'
import { PageLayout } from '../shared/layout/PageLayout.tsx'

export function AppLayout() {
  const { status, user } = useSession()
  const links = [{ to: '/chamados', label: 'Catálogo' }]
  if (status === 'authenticated') {
    links.push({ to: '/meus-chamados', label: 'Meus chamados' })
  }

  const actions =
    status === 'authenticated' ? (
      // Logout lives on the account page (screen 15), as in the prototype header
      <Link to="/conta" aria-label={`Minha conta (${user.username})`} className="rounded-full">
        <Avatar name={user.name ?? user.username} />
      </Link>
    ) : status === 'restoring' ? null : (
      <LoginButton variant="text" />
    )

  return (
    <PageLayout header={<Header links={links} actions={actions} />}>
      <Outlet />
    </PageLayout>
  )
}
