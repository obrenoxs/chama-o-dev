import type { ReactNode } from 'react'
import { Footer } from './Footer.tsx'

export function PageLayout({ header, children }: { header: ReactNode; children: ReactNode }) {
  return (
    <div className="relative isolate flex min-h-screen flex-col overflow-hidden">
      {/* The navy circle only fits behind the whole menu from xl up (see Header) */}
      <div aria-hidden="true" className="circle-navy -z-10 hidden xl:block" />
      <div aria-hidden="true" className="circle-yellow -z-10 hidden md:block" />
      {header}
      {/* A column, so a short page can center itself with my-auto */}
      <main className="mx-auto flex w-full max-w-page flex-1 flex-col px-7 lg:px-11">{children}</main>
      <Footer />
    </div>
  )
}
