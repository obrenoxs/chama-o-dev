import type { ReactNode } from 'react'
import { Footer } from './Footer.tsx'

export function PageLayout({ header, children }: { header: ReactNode; children: ReactNode }) {
  return (
    <div className="flex min-h-screen flex-col">
      {header}
      <main className="mx-auto w-full max-w-page flex-1 px-7">{children}</main>
      <Footer />
    </div>
  )
}
