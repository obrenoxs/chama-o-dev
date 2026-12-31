import type { ReactNode } from 'react'
import { Footer } from './Footer.tsx'

export function PageLayout({ header, children }: { header: ReactNode; children: ReactNode }) {
  return (
    <div className="relative isolate flex min-h-screen flex-col overflow-hidden">
      {/* The navy circle only fits behind the whole menu from xl up (see Header) */}
      <div aria-hidden="true" className="circle-navy -z-10 hidden xl:block" />
      <div aria-hidden="true" className="circle-yellow -z-10 hidden md:block" />
      {/* First stop of the keyboard, visible only when focused */}
      <a
        href="#conteudo"
        className="sr-only rounded-control bg-navy font-bold text-cream focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-10 focus:px-4 focus:py-2"
      >
        Pular para o conteúdo
      </a>
      {header}
      {/* A column, so a short page can center itself with my-auto */}
      <main
        id="conteudo"
        tabIndex={-1}
        className="mx-auto flex w-full max-w-page flex-1 flex-col px-7 focus:outline-none lg:px-11"
      >{children}</main>
      <Footer />
    </div>
  )
}
