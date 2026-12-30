import type { ComponentProps } from 'react'

export function Card({ className = '', ...props }: ComponentProps<'div'>) {
  return <div className={`rounded-card border-hairline border-beige bg-paper p-5 ${className}`} {...props} />
}
