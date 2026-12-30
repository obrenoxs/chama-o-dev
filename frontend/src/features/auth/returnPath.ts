/*
 * The trip to GitHub reloads the page, so the path to come back to is kept in
 * sessionStorage (docs/08, section 4). Only an internal path: never a token or other data.
 */
export const RETURN_PATH_KEY = 'chama-o-dev:return-to'

const PAGES_NOT_TO_RETURN_TO = ['/', '/auth/callback', '/sessao-expirada']

export function isInternalPath(path: string): boolean {
  return (
    path.startsWith('/') &&
    !path.startsWith('//') &&
    !path.startsWith('/\\') &&
    // Browsers drop tabs and line breaks from URLs, which could turn "/\t/host" into "//host"
    !/\p{Cc}/u.test(path)
  )
}

export function saveReturnPath(path: string) {
  const pathname = path.split(/[?#]/)[0] ?? ''
  if (isInternalPath(path) && !PAGES_NOT_TO_RETURN_TO.includes(pathname)) {
    sessionStorage.setItem(RETURN_PATH_KEY, path)
  } else {
    // A path left by an abandoned login must not be used by the next one
    sessionStorage.removeItem(RETURN_PATH_KEY)
  }
}

// Checked again on the way out: the stored value is not trusted
export function peekReturnPath(): string | null {
  const path = sessionStorage.getItem(RETURN_PATH_KEY)
  return path !== null && isInternalPath(path) ? path : null
}

export function takeReturnPath(): string | null {
  const path = peekReturnPath()
  sessionStorage.removeItem(RETURN_PATH_KEY)
  return path
}
