import { useMutation } from '@tanstack/react-query'
import { useEffect, useRef, useState, type SyntheticEvent } from 'react'
import { ApiError } from '../../../shared/api/apiError.ts'
import { Button } from '../../../shared/ui/Button.tsx'
import { Field } from '../../../shared/ui/Field.tsx'
import { deleteAccountRequest } from '../api.ts'

type Props = {
  username: string
  onCancel: () => void
  // Ends the session: the account no longer exists
  onDeleted: () => Promise<void>
}

export function DeleteAccountDialog({ username, onCancel, onDeleted }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [typed, setTyped] = useState('')
  // Irreversible: never retried on its own
  const deletion = useMutation({
    mutationFn: async () => {
      await deleteAccountRequest(typed)
      await onDeleted()
    },
  })
  const confirmed = typed === username
  // After success the button stays locked until the page is left
  const busy = deletion.isPending || deletion.isSuccess

  // Modal: the browser keeps the focus inside and closes on Escape
  useEffect(() => {
    dialog.current?.showModal()
  }, [])

  const submit = (event: SyntheticEvent) => {
    event.preventDefault()
    if (confirmed && !busy) {
      deletion.mutate()
    }
  }

  const notConfirmed =
    deletion.error instanceof ApiError && deletion.error.code === 'ACCOUNT_DELETION_NOT_CONFIRMED'

  return (
    <dialog
      ref={dialog}
      aria-labelledby="delete-account-title"
      className="m-auto w-full max-w-sm rounded-card border-hairline border-beige bg-paper p-6 text-navy backdrop:bg-navy/50"
      onCancel={(event) => {
        event.preventDefault()
        if (!busy) {
          onCancel()
        }
      }}
    >
      <form className="flex flex-col gap-3" onSubmit={submit}>
        <h2 id="delete-account-title" className="text-section font-extrabold">
          Excluir sua conta?
        </h2>
        <p className="text-muted">
          Seu perfil e seu histórico serão apagados de vez. Para confirmar, digite seu usuário:{' '}
          <strong className="text-navy">{username}</strong>
        </p>
        <Field
          label="Seu usuário"
          hideLabel
          placeholder={username}
          autoComplete="off"
          value={typed}
          {...(notConfirmed && { error: 'O nome digitado não confere com o da conta' })}
          onChange={(event) => {
            setTyped(event.target.value)
          }}
        />
        {deletion.isError && !notConfirmed && (
          <p role="alert" className="text-support text-error">
            Não conseguimos confirmar a exclusão. Recarregue a página para ver se a conta ainda existe
          </p>
        )}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="secondary" disabled={busy} onClick={onCancel}>
            Cancelar
          </Button>
          <Button type="submit" variant="danger" disabled={!confirmed || busy}>
            Excluir minha conta
          </Button>
        </div>
      </form>
    </dialog>
  )
}
