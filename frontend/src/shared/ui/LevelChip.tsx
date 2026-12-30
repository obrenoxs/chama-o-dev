import type { Difficulty } from '../api/types.ts'

const levels: Record<Difficulty, { label: string; colors: string }> = {
  EASY: { label: 'fácil', colors: 'bg-easy text-on-easy' },
  MEDIUM: { label: 'médio', colors: 'bg-medium text-on-medium' },
  HARD: { label: 'difícil', colors: 'bg-hard text-on-hard' },
}

export function LevelChip({ difficulty }: { difficulty: Difficulty }) {
  const { label, colors } = levels[difficulty]
  return <span className={`rounded-full px-2.5 py-1 text-tag font-bold ${colors}`}>{label}</span>
}
