// @vitest-environment node
import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

interface VercelConfig {
  rewrites: { source: string; destination: string }[]
  headers: { source: string; headers: { key: string; value: string }[] }[]
}

const config = JSON.parse(
  readFileSync(new URL('../vercel.json', import.meta.url), 'utf8'),
) as VercelConfig

const headersOf = (source: string) =>
  new Map(
    config.headers.find((rule) => rule.source === source)?.headers.map((h) => [h.key, h.value]),
  )

const API_PATHS = ['/api/:path*', '/oauth2/:path*', '/login/:path*']

describe('vercel.json', () => {
  it('sends the API paths to one HTTPS back-end before falling back to the app', () => {
    const rules = config.rewrites
    expect(rules.map((rule) => rule.source)).toEqual([...API_PATHS, '/(.*)'])
    expect(rules.at(-1)?.destination).toBe('/index.html')

    const origins = rules.slice(0, -1).map((rule) => new URL(rule.destination).origin)
    expect(new Set(origins).size).toBe(1)
    expect(origins[0]).toMatch(/^https:\/\//)
  })

  it('never lets the CDN cache an answer of the API', () => {
    for (const path of API_PATHS) {
      expect(headersOf(path).get('x-vercel-enable-rewrite-caching')).toBe('0')
    }
  })

  it('restricts what the page may load and who may frame it', () => {
    const headers = headersOf('/(.*)')
    const policy = headers.get('Content-Security-Policy') ?? ''

    expect(policy).toContain("default-src 'self'")
    expect(policy).toContain("script-src 'self';")
    expect(policy).toContain("frame-ancestors 'none'")
    expect(policy).not.toMatch(/unsafe-|\*|data:/)
    expect(headers.get('X-Content-Type-Options')).toBe('nosniff')
    expect(headers.get('Referrer-Policy')).toBe('strict-origin-when-cross-origin')
  })
})
