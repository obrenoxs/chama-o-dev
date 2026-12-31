import type { ReactNode } from 'react'
import type { CiStatus, Difficulty } from '../api/types.ts'
import { formatDay } from '../lib/formatDay.ts'
import { Card } from './Card.tsx'
import { CiBadge } from './CiBadge.tsx'
import { LevelChip } from './LevelChip.tsx'

type CompletedItem = {
  id: number
  title: string
  difficulty: Difficulty
  ciStatus: CiStatus | null
  completedAt: string | null
  detail?: string
  action?: ReactNode
}

export function CompletedList({ items }: { items: readonly CompletedItem[] }) {
  return (
    <Card className="py-1">
      <ul className="divide-y divide-beige">
        {items.map((item) => (
          <li key={item.id} className="flex flex-wrap items-center gap-x-3 gap-y-2 py-3">
            {/* On a narrow screen the second group wraps below, instead of squeezing the title */}
            <div className="flex min-w-0 flex-1 basis-56 items-center gap-3">
              <LevelChip difficulty={item.difficulty} />
              <div className="min-w-0">
                <p className="font-bold">{item.title}</p>
                {item.detail && <p className="font-mono text-tag text-muted">{item.detail}</p>}
              </div>
            </div>
            <div className="flex items-center gap-3">
              {item.ciStatus && <CiBadge status={item.ciStatus} />}
              {item.completedAt && (
                <time dateTime={item.completedAt} className="text-muted">
                  {formatDay(item.completedAt)}
                </time>
              )}
              {item.action}
            </div>
          </li>
        ))}
      </ul>
    </Card>
  )
}
