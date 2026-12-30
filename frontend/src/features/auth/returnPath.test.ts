import { afterEach, describe, expect, it } from 'vitest'
import { isInternalPath, RETURN_PATH_KEY, saveReturnPath, takeReturnPath } from './returnPath.ts'

afterEach(() => {
  sessionStorage.clear()
})

describe('return path', () => {
  it.each(['/conta', '/chamados?difficulty=EASY&page=1', '/perfil/anasouza'])(
    'accepts the internal path %s',
    (path) => {
      expect(isInternalPath(path)).toBe(true)
    },
  )

  it.each(['', 'conta', '//evil.example', '/\\evil.example', '/\t/evil.example', 'https://evil.example', 'javascript:alert(1)'])(
    'refuses %j',
    (path) => {
      expect(isInternalPath(path)).toBe(false)
      saveReturnPath(path)
      expect(sessionStorage).toHaveLength(0)
    },
  )

  it('is used once', () => {
    saveReturnPath('/conta')

    expect(takeReturnPath()).toBe('/conta')
    expect(takeReturnPath()).toBeNull()
  })

  it.each(['/', '/auth/callback?error=login_failed', '/sessao-expirada'])(
    'forgets an older path when the login starts on %s',
    (path) => {
      sessionStorage.setItem(RETURN_PATH_KEY, '/conta')

      saveReturnPath(path)

      expect(takeReturnPath()).toBeNull()
    },
  )
})
