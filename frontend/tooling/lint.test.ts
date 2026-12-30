// @vitest-environment node
import { ESLint } from 'eslint'
import { describe, expect, it } from 'vitest'

// eslint-plugin-jsx-a11y runs on an ESLint version it does not declare (see "overrides")
const inaccessible = `
export function Probe() {
  return (
    <div onClick={() => undefined}>
      <img src="logo.png" />
      <a>sem destino</a>
      <label>Sem campo</label>
      <span role="button" onClick={() => undefined}>Falso botão</span>
      <input autoFocus />
    </div>
  )
}
`

describe('lint gate', () => {
  it('reports accessibility errors', { timeout: 30_000 }, async () => {
    const eslint = new ESLint({ cwd: `${import.meta.dirname}/..` })

    const [result] = await eslint.lintText(inaccessible, { filePath: 'src/app/App.tsx' })

    expect(result?.fatalErrorCount).toBe(0)
    expect(result?.messages.map((message) => message.ruleId)).toEqual(
      expect.arrayContaining([
        'jsx-a11y/alt-text',
        'jsx-a11y/anchor-is-valid',
        'jsx-a11y/click-events-have-key-events',
        'jsx-a11y/label-has-associated-control',
        'jsx-a11y/interactive-supports-focus',
        'jsx-a11y/no-autofocus',
      ]),
    )
  })
})
