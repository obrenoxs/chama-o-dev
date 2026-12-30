import type { CiStatus } from '../api/types.ts'

const statuses: Record<CiStatus, { label: string; colors: string }> = {
  PASSING: { label: 'CI passando', colors: 'bg-easy text-on-easy' },
  FAILING: { label: 'CI falhando', colors: 'bg-hard text-on-hard' },
  UNAVAILABLE: { label: 'CI indisponível', colors: 'bg-ci-unavailable text-on-ci-unavailable' },
}

export function CiBadge({ status }: { status: CiStatus }) {
  const { label, colors } = statuses[status]
  return <span className={`rounded-full px-2.5 py-1 text-tag font-bold ${colors}`}>{label}</span>
}
