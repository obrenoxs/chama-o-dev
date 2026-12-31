import { useSession } from '../features/auth/hooks/useSession.ts'
import { CatalogPage } from '../features/catalog/components/CatalogPage.tsx'

export function CatalogRoute() {
  const { status } = useSession()
  const audience = status === 'restoring' ? null : status === 'authenticated' ? 'member' : 'visitor'
  return <CatalogPage audience={audience} />
}
