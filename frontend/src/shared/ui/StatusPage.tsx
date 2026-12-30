import type { ReactNode } from 'react'

type StatusPageProps = {
  title: string
  description: string
  // Icon or short code above the title
  mark?: ReactNode
  action?: ReactNode
}

// Full-page message (screens 08 and 09)
export function StatusPage({ title, description, mark, action }: StatusPageProps) {
  return (
    <div className="flex flex-col items-center gap-3 py-16 text-center">
      {mark}
      <h1 className="text-heading font-extrabold">{title}</h1>
      <p className="max-w-xs text-muted">{description}</p>
      {action && <div className="mt-2">{action}</div>}
    </div>
  )
}
