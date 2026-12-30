import type { TicketType } from '../api/types.ts'

export function TypeLabel({ type }: { type: TicketType }) {
  return <span className="font-mono text-tag">{type}</span>
}
