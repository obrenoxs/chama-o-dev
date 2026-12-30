// Usage: npm --prefix frontend run screenshot -- <route> <desktop|mobile> <file.png>
import { resolve } from 'node:path'
import { chromium } from '@playwright/test'
import { createServer } from 'vite'

const widths = { desktop: 1440, mobile: 390 }
const [route, size = 'desktop', file] = process.argv.slice(2)

if (!route?.startsWith('/') || !(size in widths) || !file) {
  console.error('Usage: screenshot -- <route> <desktop|mobile> <file.png>')
  process.exit(1)
}

// Its own mocked server on a free port, closed at the end
const server = await createServer({ mode: 'mock', server: { port: 0, strictPort: false } })
await server.listen()
const browser = await chromium.launch()

try {
  const page = await browser.newPage({ viewport: { width: widths[size], height: 900 } })
  await page.goto(new URL(route, server.resolvedUrls.local[0]).href, { waitUntil: 'networkidle' })
  await page.evaluate('document.fonts.ready')
  // npm --prefix changes the working directory; relative paths are from where npm was called
  const output = resolve(process.env.INIT_CWD ?? process.cwd(), file)
  await page.screenshot({ path: output, fullPage: true })
  console.log(output)
} finally {
  await browser.close()
  await server.close()
}
