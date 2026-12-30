import { Link } from 'react-router'
import type { TicketSummaryResponse } from '../api/types.ts'
import { ticketCode } from '../lib/ticketCode.ts'
import { Card } from './Card.tsx'
import { LevelChip } from './LevelChip.tsx'
import { TagPill } from './TagPill.tsx'
import { TypeLabel } from './TypeLabel.tsx'

export function TicketCard({ ticket }: { ticket: TicketSummaryResponse }) {
  return (
    <Card className="flex h-full flex-col gap-3">
      <div className="flex items-center gap-1">
        <LevelChip difficulty={ticket.difficulty} />
        <TypeLabel type={ticket.type} />
      </div>
      <h2 className="font-extrabold">{ticket.title}</h2>
      <ul aria-label="Conceitos" className="flex flex-wrap gap-1">
        {ticket.tags.map((tag) => (
          <li key={tag}>
            <TagPill name={tag} />
          </li>
        ))}
      </ul>
      <div className="mt-auto flex items-center justify-between border-t border-dashed border-dash pt-3">
        <span className="font-mono text-tag">{ticketCode(ticket.id)}</span>
        <Link
          to={`/chamados/${String(ticket.id)}`}
          aria-label={`Ver chamado: ${ticket.title}`}
          className="font-bold"
        >
          Ver chamado ›
        </Link>
      </div>
    </Card>
  )
}
