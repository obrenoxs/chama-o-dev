import { http, HttpResponse } from 'msw'
import type { ProfileResponse } from '../../features/profile/types.ts'
import { apiError } from './handlers.ts'

export const sampleProfile: ProfileResponse = {
  username: 'anasouza',
  name: 'Ana Souza',
  avatarUrl: null,
  stats: {
    totalCompleted: 2,
    byDifficulty: { EASY: 1, MEDIUM: 1, HARD: 0 },
    byType: { FEATURE: 1, BUG: 1 },
    tags: ['paginação', 'validation'],
  },
  history: [
    {
      ticketId: 7,
      title: 'Validar CPF no cadastro',
      difficulty: 'EASY',
      type: 'FEATURE',
      tags: ['validation'],
      startedAt: '2026-12-04T12:00:00Z',
      completedAt: '2026-12-05T12:00:00Z',
      durationSeconds: 86400,
      solutionUrl: 'https://github.com/anasouza/validar-cpf',
      ciStatus: 'PASSING',
    },
    {
      ticketId: 3,
      title: 'Paginação repetida',
      difficulty: 'MEDIUM',
      type: 'BUG',
      tags: ['paginação'],
      startedAt: '2026-12-01T12:00:00Z',
      completedAt: '2026-12-02T12:00:00Z',
      durationSeconds: 86400,
      solutionUrl: 'javascript:alert(1)',
      ciStatus: 'FAILING',
    },
  ],
}

export const profileHandler = http.get('/api/profiles/:username', ({ params }) =>
  params.username === sampleProfile.username ? HttpResponse.json(sampleProfile) : apiError(404, 'USER_NOT_FOUND'),
)
