import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { App } from './app/App.tsx'
import { SessionProvider } from './features/auth/components/SessionProvider.tsx'
import { createSession } from './features/auth/session.ts'
import { createQueryClient } from './shared/api/queryClient.ts'
import './styles/fonts.ts'
import './styles/index.css'

async function start() {
  if (import.meta.env.MODE === 'mock') {
    const { worker } = await import('./test/mocks/browser.ts')
    await worker.start({ onUnhandledFrame: 'bypass' })
  }

  const root = document.getElementById('root')
  if (!root) {
    throw new Error('Missing #root element')
  }

  const queryClient = createQueryClient()
  const session = createSession(queryClient)

  createRoot(root).render(
    <StrictMode>
      <QueryClientProvider client={queryClient}>
        <BrowserRouter>
          <SessionProvider session={session}>
            <App />
          </SessionProvider>
        </BrowserRouter>
      </QueryClientProvider>
    </StrictMode>,
  )
}

void start()
