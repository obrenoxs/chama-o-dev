import { useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import { Avatar } from '../../../shared/ui/Avatar.tsx'
import { Button } from '../../../shared/ui/Button.tsx'
import { Card } from '../../../shared/ui/Card.tsx'
import { DeleteAccountDialog } from './DeleteAccountDialog.tsx'

type Props = {
  user: { username: string; name: string | null; avatarUrl: string | null }
  logout: ReactNode
  onDeleted: () => Promise<void>
}

export function AccountPage({ user, logout, onDeleted }: Props) {
  const [confirming, setConfirming] = useState(false)
  const displayName = user.name ?? user.username

  return (
    <div className="flex flex-col gap-4 py-4">
      <h1 className="text-title font-extrabold">Minha conta</h1>
      <Card className="flex flex-wrap items-center gap-4">
        <Avatar name={displayName} src={user.avatarUrl} size="large" />
        <div className="flex-1">
          <p className="text-section font-extrabold">{displayName}</p>
          <p className="font-mono text-tag text-muted">@{user.username}</p>
          <Link to={`/perfil/${user.username}`} className="text-muted underline">
            Ver meu perfil público
          </Link>
        </div>
        {logout}
      </Card>
      <Card className="flex flex-col items-start gap-2 border-error-line">
        <h2 className="font-extrabold text-error">Excluir conta</h2>
        <p className="text-muted">Apaga seu perfil, seu histórico e suas soluções. Não dá para desfazer.</p>
        <Button
          variant="danger-outline"
          onClick={() => {
            setConfirming(true)
          }}
        >
          Excluir minha conta
        </Button>
      </Card>
      {confirming && (
        <DeleteAccountDialog
          username={user.username}
          onDeleted={onDeleted}
          onCancel={() => {
            setConfirming(false)
          }}
        />
      )}
    </div>
  )
}
