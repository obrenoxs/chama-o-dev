import { ApiError } from '../../shared/api/apiError.ts'

// docs/08, "Mensagens por código de erro". Decided by the code, never by the message
const FIELD: Partial<Record<string, string>> = {
  INVALID_REPOSITORY_URL: 'Esse link não parece um repositório. Use https://github.com/usuario/repositorio',
  REPOSITORY_NOT_FOUND_OR_PRIVATE: 'Não encontramos esse repositório. Ele precisa ser público',
  REPOSITORY_NOT_FROM_TEMPLATE:
    'Esse repositório não foi criado a partir do modelo deste chamado. Use o botão "Use this template" e tente de novo',
  VALIDATION_ERROR: 'Confira o link e tente de novo',
}

const STATE_CHANGED = { title: 'O estado deste chamado mudou', message: 'Atualizamos a tela' }

const BANNER: Partial<Record<string, { title: string; message: string }>> = {
  GITHUB_UNAVAILABLE: {
    title: 'O GitHub não respondeu',
    message: 'Não deu para verificar o repositório agora. Tente de novo em instantes.',
  },
  CI_REFRESH_TOO_SOON: { title: 'Espere um pouco', message: 'Espere um minuto para atualizar de novo' },
  TICKET_ALREADY_STARTED: STATE_CHANGED,
  TICKET_NOT_IN_PROGRESS: STATE_CHANGED,
  TICKET_NOT_COMPLETED: STATE_CHANGED,
  TICKET_NOT_FOUND: STATE_CHANGED,
  TICKET_CONCURRENT_UPDATE: { title: 'Houve duas alterações ao mesmo tempo', message: 'Tente de novo' },
  // The server did answer: saying we could not reach it sends people looking in the wrong place
  INTERNAL_ERROR: { title: 'O servidor encontrou um erro', message: 'Tente de novo em instantes' },
}

const UNKNOWN = { title: 'Não conseguimos falar com o servidor', message: 'Tente de novo' }

export function describeError(error: unknown) {
  const code = error instanceof ApiError ? error.code : ''
  const field = FIELD[code]
  return field ? { field, banner: undefined } : { field: undefined, banner: BANNER[code] ?? UNKNOWN }
}
