import { useId, type ComponentProps } from 'react'

type FieldProps = ComponentProps<'input'> & {
  label: string
  hideLabel?: boolean
  error?: string
}

export function Field({ label, hideLabel, error, className = '', ...props }: FieldProps) {
  const id = useId()
  const errorId = `${id}-error`

  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <label htmlFor={id} className={hideLabel ? 'sr-only' : 'font-bold'}>
        {label}
      </label>
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={`rounded-control border bg-paper px-3 py-2 font-mono text-support ${error ? 'border-error-line' : 'border-line-strong'}`}
        {...props}
      />
      {error && (
        <p id={errorId} role="alert" className="text-support text-error">
          {error}
        </p>
      )}
    </div>
  )
}
