import type { CiStatus, Difficulty, TicketType } from '../../shared/api/types.ts'

export type ProfileResponse = {
  username: string
  name: string | null
  avatarUrl: string | null
  stats: {
    totalCompleted: number
    byDifficulty: Record<Difficulty, number>
    byType: Record<TicketType, number>
    tags: string[]
  }
  history: {
    ticketId: number
    title: string
    difficulty: Difficulty
    type: TicketType
    tags: string[]
    startedAt: string
    completedAt: string
    durationSeconds: number
    solutionUrl: string
    ciStatus: CiStatus
  }[]
}
