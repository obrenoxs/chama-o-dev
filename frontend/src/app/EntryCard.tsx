import { Link } from 'react-router'
import { LoginButton } from '../features/auth/components/LoginButton.tsx'
import { useSession } from '../features/auth/hooks/useSession.ts'
import { buttonClass } from '../shared/ui/buttonClass.ts'
import { Card } from '../shared/ui/Card.tsx'
import { Skeleton } from '../shared/ui/Skeleton.tsx'

// Card of the home: the way in for a visitor, a shortcut for a logged user
export function EntryCard() {
  const { status, user } = useSession()

  if (status === 'restoring') {
    return <Skeleton className="h-48" />
  }

  const logged = status === 'authenticated'

  return (
    <Card className="flex flex-col gap-3 text-center">
      <h2 className="text-section font-extrabold">
        {logged ? `Que bom te ver, ${user.name ?? user.username}` : 'Comece seu primeiro chamado'}
      </h2>
      <p className="text-muted">
        {logged ? 'Escolha o próximo chamado no catálogo.' : 'Sem e-mail e sem senha. Só com o GitHub.'}
      </p>
      {logged ? (
        <>
          <Link to="/chamados" className={buttonClass('primary')}>
            Ver o catálogo
          </Link>
          <Link to="/meus-chamados" className="self-center text-muted underline">
            ir para meus chamados
          </Link>
        </>
      ) : (
        <>
          <LoginButton />
          <p className="text-muted">
            ou{' '}
            <Link to="/chamados" className="underline">
              ver o catálogo sem entrar
            </Link>
          </p>
        </>
      )}
    </Card>
  )
}
