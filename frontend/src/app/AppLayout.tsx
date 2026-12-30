import { Outlet } from 'react-router'
import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { LogoutButton } from '../features/auth/components/LogoutButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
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
      <>
        <span>{user.username}</span>
        <LogoutButton />
      </>
    ) : status === 'restoring' ? null : (
      <LoginButton variant="text" />
    )

  return (
    <PageLayout header={<Header links={links} actions={actions} />}>
      <Outlet />
    </PageLayout>
  )
}
