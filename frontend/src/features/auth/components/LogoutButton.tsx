import { useState } from 'react'
import { Button } from '../../../shared/ui/Button.tsx'
import { useSession } from '../hooks/useSession.ts'

export function LogoutButton() {
  const { logout } = useSession()
  const [pending, setPending] = useState(false)
  const [failed, setFailed] = useState(false)

  async function handleClick() {
    setPending(true)
    setFailed(false)
    try {
      await logout()
    } catch {
      setFailed(true)
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="flex flex-col items-center gap-1">
      <Button variant="secondary" disabled={pending} onClick={() => void handleClick()}>
        Sair
      </Button>
      {failed && (
        <p role="alert" className="text-support text-error">
          Não conseguimos sair. Tente de novo
        </p>
      )}
    </div>
  )
}
