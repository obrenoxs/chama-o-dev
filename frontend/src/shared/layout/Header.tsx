import type { ReactNode } from 'react'
import { Link, NavLink } from 'react-router'
import logo from '../../assets/logo-icon.svg'

type HeaderProps = {
  // Decided by the app: shared/ does not know about the session
  links: readonly { to: string; label: string }[]
  actions?: ReactNode
}

export function Header({ links, actions }: HeaderProps) {
  return (
    <header className="mx-auto flex w-full max-w-page flex-wrap items-center justify-between gap-3 p-6">
      <Link to="/" className="flex items-center gap-2.5 font-extrabold">
        <img src={logo} alt="" className="size-8" />
        Chama o Dev
      </Link>
      <div className="flex items-center gap-4">
        <nav aria-label="Principal">
          <ul className="flex gap-4">
            {links.map((link) => (
              <li key={link.to}>
                <NavLink to={link.to} className={({ isActive }) => (isActive ? 'font-bold' : '')}>
                  {link.label}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
        {actions}
      </div>
    </header>
  )
}
