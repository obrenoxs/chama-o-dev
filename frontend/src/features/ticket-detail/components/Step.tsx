import type { ReactNode } from 'react'

type StepProps = {
  number: number
  title: string
  state: 'done' | 'current' | 'waiting'
  // The step in focus gets a border
  focus?: 'orange' | 'green'
  children: ReactNode
}

const circles = { done: 'bg-success text-cream', current: 'bg-navy text-cream', waiting: 'bg-line-strong text-cream' }
const borders = { orange: 'border-2 border-orange bg-paper', green: 'border-2 border-success bg-paper' }

export function Step({ number, title, state, focus, children }: StepProps) {
  return (
    <li
      className={`flex min-w-0 flex-col gap-2 rounded-card p-5 ${focus ? borders[focus] : 'border-hairline border-beige bg-paper-muted'}`}
    >
      <h2 className="flex items-center gap-2 font-extrabold">
        <span
          aria-hidden="true"
          className={`flex size-6 items-center justify-center rounded-full text-support ${circles[state]}`}
        >
          {state === 'done' ? '✓' : number}
        </span>
        {title}
      </h2>
      {children}
    </li>
  )
}
