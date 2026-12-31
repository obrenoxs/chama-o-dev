import { lazy, Suspense } from 'react'
import { Route, Routes } from 'react-router'
import { AuthCallbackPage } from '../features/auth/components/AuthCallbackPage.tsx'
import { LogoutButton } from '../features/auth/components/LogoutButton.tsx'
import { ProtectedRoute } from '../features/auth/components/ProtectedRoute.tsx'
import { SessionExpiredPage } from '../features/auth/components/SessionExpiredPage.tsx'
import { HomePage } from '../features/home/components/HomePage.tsx'
import { HowItWorksPage } from '../features/home/components/HowItWorksPage.tsx'
import { ProfilePage } from '../features/profile/components/ProfilePage.tsx'
import { AppLayout } from './AppLayout.tsx'
import { CatalogRoute } from './CatalogRoute.tsx'
import { EntryCard } from './EntryCard.tsx'
import { MyTicketsRoute } from './MyTicketsRoute.tsx'
import { NotFoundPage } from './NotFoundPage.tsx'
import { TicketDetailRoute } from './TicketDetailRoute.tsx'
import { ProvisionalPage } from './ProvisionalPage.tsx'

// The constant condition keeps the showcase out of the production build
const UiShowcase = import.meta.env.DEV ? lazy(() => import('./dev/UiShowcase.tsx')) : null

export function App() {
  return (
    <Suspense>
      <Routes>
        {UiShowcase && <Route path="/dev/ui" element={<UiShowcase />} />}
        <Route element={<AppLayout />}>
          <Route path="/" element={<HomePage entry={<EntryCard />} />} />
          <Route path="/como-funciona" element={<HowItWorksPage />} />
          <Route path="/chamados" element={<CatalogRoute />} />
          <Route path="/chamados/:id" element={<TicketDetailRoute />} />
          <Route path="/perfil/:username" element={<ProfilePage notFound={<NotFoundPage />} />} />
          <Route path="/auth/callback" element={<AuthCallbackPage />} />
          <Route path="/sessao-expirada" element={<SessionExpiredPage />} />
          <Route
            path="/meus-chamados"
            element={
              <ProtectedRoute>
                <MyTicketsRoute />
              </ProtectedRoute>
            }
          />
          <Route
            path="/conta"
            element={
              <ProtectedRoute>
                <ProvisionalPage title="Minha conta" action={<LogoutButton />} />
              </ProtectedRoute>
            }
          />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </Suspense>
  )
}
