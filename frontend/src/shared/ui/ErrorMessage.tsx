import { Button } from './Button.tsx'
import { WarningIcon } from './icons.tsx'

type ErrorMessageProps = {
  title: string
  message: string
  onRetry?: () => void
}

export function ErrorMessage({ title, message, onRetry }: ErrorMessageProps) {
  return (
    <div role="alert" className="flex gap-3 rounded-control border border-warning-line bg-warning p-3 text-on-medium">
      <WarningIcon />
      <div className="flex flex-col items-start gap-1">
        <p className="font-bold">{title}</p>
        <p>{message}</p>
        {onRetry && (
          <Button variant="secondary" className="mt-2" onClick={onRetry}>
            Tentar de novo
          </Button>
        )}
      </div>
    </div>
  )
}
