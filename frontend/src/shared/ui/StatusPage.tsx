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
    <div className="my-auto flex flex-col items-center gap-3 py-16 text-center lg:gap-4 lg:py-24">
      {mark}
      <h1 className="text-heading font-extrabold lg:text-title">{title}</h1>
      <p className="max-w-xs text-muted lg:max-w-md lg:text-section">{description}</p>
      {action && <div className="mt-2">{action}</div>}
    </div>
  )
}
