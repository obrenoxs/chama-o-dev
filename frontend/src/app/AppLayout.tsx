import { Link, Outlet, useLocation } from 'react-router'
import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
import { Avatar } from '../shared/ui/Avatar.tsx'
import { Header } from '../shared/layout/Header.tsx'
import { PageLayout } from '../shared/layout/PageLayout.tsx'
import { usePageChange } from './usePageChange.ts'

export function AppLayout() {
  const { status, user } = useSession()
  const { pathname } = useLocation()
  usePageChange('conteudo')
  const links = [
    { to: '/chamados', label: 'Catálogo' },
    status === 'authenticated'
      ? { to: '/meus-chamados', label: 'Meus chamados' }
      : { to: '/como-funciona', label: 'Como funciona' },
  ]
  // Screens 01 and 14 have no login in the header: the page itself leads the way
  const hasOwnEntry = pathname === '/' || pathname === '/como-funciona'

  const actions =
    status === 'authenticated' ? (
      // Logout lives on the account page (screen 15), as in the prototype header
      <Link to="/conta" aria-label={`Minha conta (${user.username})`} className="rounded-full">
        <Avatar name={user.name ?? user.username} />
      </Link>
    ) : status === 'restoring' || hasOwnEntry ? null : (
      <LoginButton variant={pathname === '/chamados' ? 'highlight' : 'text'} />
    )

  return (
    <PageLayout header={<Header links={links} actions={actions} />}>
      <Outlet />
    </PageLayout>
  )
}
