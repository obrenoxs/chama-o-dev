import { Link } from 'react-router'
import { buttonClass } from '../shared/ui/buttonClass.ts'
import { StatusPage } from '../shared/ui/StatusPage.tsx'

export function NotFoundPage() {
  return (
    <StatusPage
      mark={<p className="font-mono text-heading font-bold text-orange-dark">404</p>}
      title="Não encontramos essa página"
      description="O endereço pode ter mudado ou o chamado não está mais no catálogo."
      action={
        <Link to="/chamados" className={buttonClass('highlight')}>
          Ver o catálogo
        </Link>
      }
    />
  )
}
