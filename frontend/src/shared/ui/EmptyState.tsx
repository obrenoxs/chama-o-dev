import type { ReactNode } from 'react'

type EmptyStateProps = {
  title: string
  description: string
  icon?: ReactNode
  action?: ReactNode
}

export function EmptyState({ title, description, icon, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center gap-2 py-10 text-center">
      {icon}
      <h2 className="text-heading font-extrabold">{title}</h2>
      <p className="max-w-xs text-muted">{description}</p>
      {action && <div className="mt-2">{action}</div>}
    </div>
  )
}
