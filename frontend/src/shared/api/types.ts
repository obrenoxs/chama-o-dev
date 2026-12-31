// Values returned by the API (docs/08, section 6.1)
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type TicketType = 'FEATURE' | 'BUG'
export type CiStatus = 'PASSING' | 'FAILING' | 'UNAVAILABLE'

export type TicketSummaryResponse = {
  id: number
  title: string
  shortDescription: string
  type: TicketType
  difficulty: Difficulty
  tags: string[]
}

export type TicketStatus = 'IN_PROGRESS' | 'COMPLETED'

export type UserTicketResponse = {
  ticketId: number
  title: string
  shortDescription: string
  type: TicketType
  difficulty: Difficulty
  tags: string[]
  status: TicketStatus
  startedAt: string
  completedAt: string | null
  solutionUrl: string | null
  ciStatus: CiStatus | null
  ciCheckedAt: string | null
}

export type TicketDetailResponse = TicketSummaryResponse & { templateRepositoryUrl: string }
