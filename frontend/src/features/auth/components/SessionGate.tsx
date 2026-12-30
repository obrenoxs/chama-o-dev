import { ErrorMessage } from '../../../shared/ui/ErrorMessage.tsx'
import { Skeleton } from '../../../shared/ui/Skeleton.tsx'

export function SessionLoading() {
  return (
    <div role="status" className="py-8">
      <span className="sr-only">Carregando</span>
      <Skeleton className="h-40" />
    </div>
  )
}

export function SessionUnavailable({ onRetry }: { onRetry: () => void }) {
  return (
    <div className="py-8">
      <ErrorMessage
        title="Não conseguimos falar com o servidor"
        message="Tente de novo em instantes."
        onRetry={onRetry}
      />
    </div>
  )
}
