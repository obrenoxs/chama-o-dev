import { useLocation } from 'react-router'
import { buttonClass } from '../../../shared/ui/buttonClass.ts'
import { GitHubIcon } from '../../../shared/ui/icons.tsx'
import { saveReturnPath } from '../returnPath.ts'

const LOGIN_URL = '/oauth2/authorization/github'

type LoginButtonProps = {
  // Defaults to the current page
  returnTo?: string
  // text: the "Entrar" link of the header
  variant?: 'button' | 'text'
}

// A real link: login is a page navigation, never a fetch
export function LoginButton({ returnTo, variant = 'button' }: LoginButtonProps) {
  const location = useLocation()

  return (
    <a
      href={LOGIN_URL}
      className={variant === 'button' ? buttonClass('primary') : undefined}
      onClick={() => {
        saveReturnPath(returnTo ?? location.pathname + location.search)
      }}
    >
      {variant === 'button' ? (
        <>
          <GitHubIcon />
          Entrar com GitHub
        </>
      ) : (
        'Entrar'
      )}
    </a>
  )
}
