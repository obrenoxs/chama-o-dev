import { describe, expect, it } from 'vitest'

const url = (path: string) => new URL(path, window.location.origin)

describe('mocked API', () => {
  it('answers a known route', async () => {
    const response = await fetch(url('/api/tickets?difficulty=EASY'))

    await expect(response.json()).resolves.toMatchObject({ content: [], totalElements: 0 })
  })

  it('rejects a request without a handler', async () => {
    await expect(fetch(url('/api/unknown'))).rejects.toThrow()
  })
})
