import { useState, type SyntheticEvent } from 'react'
import { Button } from '../../../shared/ui/Button.tsx'
import { Field } from '../../../shared/ui/Field.tsx'

type SolutionFormProps = {
  initial?: string
  submitLabel: string
  highlight?: boolean
  error?: string | undefined
  pending: boolean
  onSubmit: (solutionUrl: string) => void
}

export function SolutionForm({ initial = '', submitLabel, highlight, error, pending, onSubmit }: SolutionFormProps) {
  const [url, setUrl] = useState(initial)

  const submit = (event: SyntheticEvent) => {
    event.preventDefault()
    if (url.trim()) {
      onSubmit(url.trim())
    }
  }

  return (
    <form className="flex flex-col gap-2" onSubmit={submit}>
      <Field
        label="Link da sua solução"
        hideLabel
        placeholder="https://github.com/voce/solucao"
        value={url}
        maxLength={300}
        required
        {...(error && { error })}
        onChange={(event) => {
          setUrl(event.target.value)
        }}
      />
      <Button type="submit" variant={highlight ? 'highlight' : 'secondary'} disabled={pending}>
        {pending ? 'Verificando…' : submitLabel}
      </Button>
    </form>
  )
}
