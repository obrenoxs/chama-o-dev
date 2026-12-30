import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { App } from './app/App.tsx'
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

  createRoot(root).render(
    <StrictMode>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </StrictMode>,
  )
}

void start()
