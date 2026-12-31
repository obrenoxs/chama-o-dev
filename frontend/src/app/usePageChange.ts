import { useEffect, useRef } from 'react'
import { useLocation } from 'react-router'

const TITLES: [RegExp, (match: string) => string][] = [
  [/^\/$/, () => ''],
  [/^\/como-funciona$/, () => 'Como funciona'],
  [/^\/chamados$/, () => 'Catálogo'],
  [/^\/chamados\/(\d+)$/, (id) => `Chamado #${id.padStart(3, '0')}`],
  [/^\/perfil\/([A-Za-z0-9-]+)$/, (username) => `Perfil de ${username}`],
  [/^\/meus-chamados$/, () => 'Meus chamados'],
  [/^\/conta$/, () => 'Minha conta'],
  [/^\/auth\/callback$/, () => 'Entrando'],
  [/^\/sessao-expirada$/, () => 'Sessão expirada'],
]

function titleFor(pathname: string): string {
  for (const [pattern, title] of TITLES) {
    const match = pattern.exec(pathname)
    if (match) {
      const page = title(match[1] ?? '')
      return page ? `${page} · Chama o Dev` : 'Chama o Dev'
    }
  }
  return 'Página não encontrada · Chama o Dev'
}

/*
 * A single page app does none of what a browser does between pages: name the tab,
 * go back to the top and move the focus to the new content.
 */
export function usePageChange(contentId: string) {
  const { pathname } = useLocation()
  const previous = useRef(pathname)

  useEffect(() => {
    document.title = titleFor(pathname)
    // Not on the first load, where the browser is already at the start
    if (previous.current !== pathname) {
      previous.current = pathname
      window.scrollTo(0, 0)
      document.getElementById(contentId)?.focus({ preventScroll: true })
    }
  }, [pathname, contentId])
}
