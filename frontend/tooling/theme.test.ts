// @vitest-environment node
import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const theme = readFileSync(`${import.meta.dirname}/../src/styles/theme.css`, 'utf-8')

function color(name: string): string {
  const value = new RegExp(`--color-${name}: (#[0-9a-f]{6});`).exec(theme)?.[1]
  if (!value) {
    throw new Error(`Missing color token: ${name}`)
  }
  return value
}

// WCAG 2.x relative luminance and contrast ratio
function luminance(hex: string): number {
  const [r = 0, g = 0, b = 0] = [1, 3, 5].map((start) => {
    const channel = parseInt(hex.slice(start, start + 2), 16) / 255
    return channel <= 0.03928 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function contrast(text: string, background: string): number {
  const [light = 0, dark = 0] = [luminance(color(text)), luminance(color(background))].sort(
    (a, b) => b - a,
  )
  return (light + 0.05) / (dark + 0.05)
}

describe('wide screens', () => {
  const styles = readFileSync(`${import.meta.dirname}/../src/styles/index.css`, 'utf-8')

  it('scales from 1024px up, relative to the size the user chose', () => {
    expect(styles).toMatch(/@media \(width >= 64rem\) \{\s*html \{\s*font-size: 125%;/)
  })
})

describe('design tokens', () => {
  it.each([
    ['cream', '#f6efe3'],
    ['paper', '#fffaf2'],
    ['beige', '#d9cfbd'],
    ['navy', '#1b1a2e'],
    ['orange', '#ff7a1a'],
    ['orange-dark', '#d9580a'],
    ['yellow-soft', '#ffe6a3'],
  ])('keeps %s as in docs/07', (name, value) => {
    expect(color(name)).toBe(value)
  })

  it('removes the default Tailwind palette, fonts, sizes, radii and shadows', () => {
    for (const namespace of ['color', 'font', 'text', 'radius', 'shadow']) {
      expect(theme).toContain(`--${namespace}-*: initial;`)
    }
  })

  it.each([
    ['navy', 'cream'],
    ['navy', 'paper'],
    ['navy', 'sand'],
    ['navy', 'orange'],
    ['muted', 'cream'],
    ['muted', 'paper'],
    ['cream', 'navy'],
    ['white', 'danger'],
    ['on-easy', 'easy'],
    ['on-medium', 'warning'],
    ['error', 'paper'],
    ['on-medium', 'medium'],
    ['on-hard', 'hard'],
    ['on-ci-unavailable', 'ci-unavailable'],
  ])('%s text on %s is readable (4.5:1)', (text, background) => {
    expect(contrast(text, background)).toBeGreaterThanOrEqual(4.5)
  })

  it('allows the dark orange on cream only as large text (3:1)', () => {
    expect(contrast('orange-dark', 'cream')).toBeGreaterThanOrEqual(3)
    expect(contrast('orange-dark', 'cream')).toBeLessThan(4.5)
  })

  it('shows why the main orange is never text on cream', () => {
    expect(contrast('orange', 'cream')).toBeLessThan(3)
  })
})
