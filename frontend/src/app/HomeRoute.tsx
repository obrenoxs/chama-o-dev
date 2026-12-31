import { useLocation } from 'react-router'
import { HomePage } from '../features/home/components/HomePage.tsx'
import { EntryCard } from './EntryCard.tsx'

export function HomeRoute() {
  const state = useLocation().state as { accountDeleted?: boolean } | null
  return (
    <>
      {state?.accountDeleted && (
        <p role="status" className="mt-4 rounded-control bg-easy p-3 text-center font-bold text-on-easy">
          Sua conta foi excluída
        </p>
      )}
      <HomePage entry={<EntryCard />} />
    </>
  )
}
