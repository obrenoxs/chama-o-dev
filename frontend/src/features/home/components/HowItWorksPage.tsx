import { Link } from 'react-router'
import { buttonClass } from '../../../shared/ui/buttonClass.ts'
import { Card } from '../../../shared/ui/Card.tsx'

const STEPS = [
  { title: 'Escolha', text: 'Veja o catálogo e escolha um chamado do seu nível.' },
  { title: 'Resolva', text: 'Crie sua cópia do repositório, leia o ticket e faça os testes passarem.' },
  { title: 'Entregue', text: 'Envie o link da sua solução e mostre no seu perfil.' },
]

const GOOD_TO_KNOW = [
  'Os níveis são fácil, médio e difícil, e os chamados são bug ou feature.',
  'O selo de CI mostra se os testes passam na sua solução. Ele é só uma informação.',
  'O link da solução fica público no seu perfil.',
  'No começo, todos os chamados são em Java.',
]

export function HowItWorksPage() {
  return (
    <div className="my-auto flex flex-col gap-4 py-4">
      <header>
        <h1 className="text-title font-extrabold">Como funciona</h1>
        {/* Narrow enough to stay clear of the navy circle */}
        <p className="mt-2 max-w-md text-muted">
          Cada chamado é um repositório de uma empresa fictícia, com ticket, critérios e testes.
        </p>
      </header>
      <ol className="grid gap-3 md:grid-cols-3">
        {STEPS.map((step, index) => (
          <li key={step.title} className="flex">
            <Card className="w-full">
              <span
                aria-hidden="true"
                className="flex size-6 items-center justify-center rounded-full bg-navy text-support font-bold text-cream"
              >
                {index + 1}
              </span>
              <h2 className="mt-3 font-extrabold">{step.title}</h2>
              <p className="mt-1 text-muted">{step.text}</p>
            </Card>
          </li>
        ))}
      </ol>
      <Card>
        <h2 className="font-extrabold">Bom saber</h2>
        <ul className="mt-2 flex flex-col gap-1">
          {GOOD_TO_KNOW.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      </Card>
      <Link to="/chamados" className={`${buttonClass('highlight')} self-center`}>
        Ver chamados
      </Link>
    </div>
  )
}
