import { lazy, Suspense } from 'react'
import { Route, Routes } from 'react-router'

// The constant condition keeps the showcase out of the production build
const UiShowcase = import.meta.env.DEV ? lazy(() => import('./dev/UiShowcase.tsx')) : null

export function App() {
  return (
    <Suspense>
      <Routes>
        {UiShowcase && <Route path="/dev/ui" element={<UiShowcase />} />}
        <Route
          path="*"
          element={
            <main>
              <h1>Chama o Dev</h1>
              <p>Estamos montando as telas</p>
            </main>
          }
        />
      </Routes>
    </Suspense>
  )
}
