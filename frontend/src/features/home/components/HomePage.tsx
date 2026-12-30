import type { ReactNode } from 'react'

// Fixed numbers of the project (screen 01): no API call
const NUMBERS = [
  { value: '60', label: 'chamados' },
  { value: '3', label: 'níveis' },
  { value: 'Java', label: 'no início' },
]

// The entry card comes from the app: it depends on the session
export function HomePage({ entry }: { entry: ReactNode }) {
  return (
    <div className="grid items-center gap-8 py-4 md:grid-cols-2 md:py-10">
      <div>
        <h1 className="text-title font-extrabold">
          Tem um chamado aberto. <span className="block text-orange-dark">Chama o Dev.</span>
        </h1>
        <p className="mt-4 max-w-sm text-muted">
          Resolva bugs e features de uma empresa fictícia e mostre no seu perfil.
        </p>
        <ul className="mt-4 flex gap-6">
          {NUMBERS.map((number) => (
            <li key={number.label}>
              <strong className="block text-heading font-extrabold">{number.value}</strong>
              {number.label}
            </li>
          ))}
        </ul>
      </div>
      <div className="w-full max-w-sm justify-self-center md:justify-self-end">{entry}</div>
    </div>
  )
}
