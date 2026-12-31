import type { ReactNode } from 'react'

// The entry card comes from the app: it depends on the session
export function HomePage({ entry }: { entry: ReactNode }) {
  return (
    <div className="my-auto grid items-center gap-8 py-4 md:grid-cols-2 md:py-10">
      <div>
        <h1 className="text-title font-extrabold">
          Tem um chamado aberto. <span className="block text-orange-dark">Chama o Dev.</span>
        </h1>
        <p className="mt-4 max-w-sm text-muted">
          Resolva bugs e features de uma empresa fictícia e mostre no seu perfil.
        </p>
      </div>
      <div className="w-full max-w-sm justify-self-center md:justify-self-end">{entry}</div>
    </div>
  )
}
