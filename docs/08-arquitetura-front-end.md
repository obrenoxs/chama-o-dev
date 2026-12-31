# Chama o Dev: Arquitetura do Front-end

> Documento 08. Como o front-end é organizado e como ele conversa com a API. Complementa o documento 05 (API, login e erros), o 06 (identidade) e o 07 (design padrão). As telas aprovadas estão em `docs/telas/`.

## 1. Princípios

1. **O front-end não decide regra de negócio.** Quem decide é a API (documento 03). O front-end mostra o estado, chama as rotas e traduz os erros em mensagens.
2. **Fiel ao protótipo.** Cada tela deve ficar igual à imagem de `docs/telas/`, usando só as cores, fontes e componentes do documento 07.
3. **Segurança primeiro na sessão.** O access token vive só na memória; o refresh token é um cookie que o JavaScript nunca enxerga (documento 05, Parte 3).
4. **Poucas dependências.** Cada pacote novo é um risco; só entra com justificativa e com o OK do Breno.
5. **Entender antes de copiar.** Cada item termina com o relatório explicativo, como no back-end.

## 2. Stack

| Peça | Escolha | Papel |
|---|---|---|
| Linguagem | TypeScript (modo estrito) | Tipos para as respostas da API; erros pegos antes de rodar |
| Base | React + Vite | Telas como componentes; servidor de desenvolvimento rápido |
| Rotas | React Router | Uma rota por tela |
| Dados da API | TanStack Query | Cache, carregando e erro das chamadas |
| Estilo | Tailwind CSS | O tema do documento 07 vira configuração (seção 8) |
| Fontes | Plus Jakarta Sans e JetBrains Mono, **hospedadas no próprio projeto** (pacotes `@fontsource`) | Sem chamada a servidor de fontes de terceiros |
| Testes | Vitest + Testing Library + MSW | Testes de tela e de sessão com a API simulada |
| Fim a fim | Playwright | Capturas para conferir com o protótipo e poucos testes de fumaça |
| Qualidade | ESLint (com regras de acessibilidade) e verificação de tipos | Portão do `npm run verify` |
| Hospedagem | Vercel | Serve o front e repassa a API para o Railway (seção 9) |

**Versões** (conferidas no registro do npm em 2026-12-30, fixas no `package.json` e no lock):

| Peça | Versão |
|---|---|
| Node.js (`frontend/.nvmrc`, usado também no CI) | 26.15.1 |
| `react`, `react-dom` | 19.3.1 |
| `react-router` | 8.5.5 |
| `@tanstack/react-query` | 5.109.0 |
| `vite` / `@vitejs/plugin-react` | 8.4.6 / 6.4.0 |
| `typescript` | 6.0.3 |
| `tailwindcss` / `@tailwindcss/vite` | 4.3.5 |
| `vitest` / `jsdom` | 5.1.2 / 31.3.0 |
| `@testing-library/react`, `dom`, `jest-dom`, `user-event` | 16.3.3, 10.4.2, 8.0.0, 14.6.15 |
| `msw` | 3.0.13 |
| `@playwright/test` | 1.66.1 |
| `eslint` / `@eslint/js` / `typescript-eslint` | 10.17.0 / 10.0.1 / 8.79.0 |
| `eslint-plugin-jsx-a11y` / `eslint-plugin-react-hooks` / `globals` | 6.10.2 / 7.1.1 / 17.15.1 |
| `@fontsource/plus-jakarta-sans`, `@fontsource/jetbrains-mono` | 6.0.1 |

Duas combinações não são as mais novas ou não são oficiais:

- **TypeScript 6.0, não 7:** o `typescript-eslint` só aceita versões abaixo da 6.1.
- **ESLint 10 com `eslint-plugin-jsx-a11y`:** o plugin declara suporte só até a 9 (que não tem mais suporte). O `overrides` do `package.json` força a combinação, e o teste `tooling/lint.test.ts` prova que as regras de acessibilidade continuam acusando erros. Quando o plugin declarar o ESLint 10, o `overrides` sai.

## 3. Onde fica e como se organiza

O front-end mora em `frontend/`, dentro deste repositório. A organização espelha a do back-end: **por funcionalidade primeiro, depois por camada**.

```
frontend/
├── package.json, package-lock.json   (o lock é versionado)
├── vite.config.ts, tsconfig*.json, eslint.config.*
├── playwright.config.ts, vercel.json
├── index.html
├── public/                           favicon e logos (de docs/identidade)
├── scripts/                          capturas de tela (Playwright)
├── tooling/                          testes das ferramentas e da configuração (lint, tema, Vercel)
├── e2e/                              testes de fumaça no navegador, com a API simulada
└── src/
    ├── main.tsx
    ├── app/                          App, rotas, provedores e os *Route, que passam a sessão às telas
    ├── features/
    │   ├── auth/                     sessão, login, callback, rota protegida
    │   ├── home/
    │   ├── catalog/                  lista, filtros, card de chamado
    │   ├── ticket-detail/            3 estados e ações
    │   ├── my-tickets/
    │   ├── profile/
    │   └── account/                  exclusão de conta
    │       (cada uma com: components/, hooks/, api.ts, types.ts)
    ├── shared/
    │   ├── api/                      cliente HTTP, ApiError, tipos comuns
    │   ├── ui/                       Button, Card, LevelChip, CiBadge, Field...
    │   ├── layout/                   cabeçalho, rodapé, estrutura da página
    │   └── lib/                      utilitários puros
    ├── styles/                       entrada do Tailwind e fontes
    └── test/                         configuração dos testes, simulações da API (MSW)
```

Regras de dependência (como no back-end): uma funcionalidade **não importa** de outra; o que for comum sobe para `shared/`. `shared/` nunca importa de `features/`. Quando uma tela precisa da sessão (catálogo, detalhe, meus chamados, conta), quem a entrega é um arquivo `*Route` em `app/`, por propriedade.

Imagens externas: só a foto do perfil, de `https://avatars.githubusercontent.com/` (sem *referrer*). A política de conteúdo do deploy precisa permitir esse endereço.

## 4. Rotas

| Rota | Tela | Acesso |
|---|---|---|
| `/` | Home | Público |
| `/chamados` | Catálogo (filtros e página na URL: `?difficulty=EASY&type=BUG&page=0`) | Público |
| `/chamados/:id` | Detalhe (disponível, em andamento ou concluído, conforme o usuário) | Público; ações exigem login |
| `/meus-chamados` | Meus chamados | Logado |
| `/perfil/:username` | Perfil público | Público |
| `/como-funciona` | Como funciona | Público |
| `/conta` | Exclusão de conta | Logado |
| `/auth/callback` | Volta do login com GitHub (destino de `app.frontend.redirect-url`) | Público |
| `/sessao-expirada` | Sessão expirada | Público |
| `*` | 404 | Público |

Rota protegida sem sessão: a própria página mostra "Entre para continuar" com o botão de login (o visitante não é mandado ao GitHub sem pedir) e, depois do login, **volta** para onde o usuário estava. Como a ida ao GitHub recarrega a página, **só o caminho de origem** é guardado no `sessionStorage` (nunca token nem outro dado), aceito apenas se for interno (começa com `/`, mas não com `//` nem `/\`) e apagado depois de usado.

O catálogo exige `difficulty` na API (documento 05, seção 7.1): por isso o filtro de nível é um controle em segmentos com **um nível sempre selecionado** (padrão: fácil), nunca "todos".

## 5. Sessão e cliente HTTP (a parte mais delicada)

### 5.1 O fluxo

```
Entrar com GitHub        window.location → /oauth2/authorization/github   (navegação de página, nunca fetch)
        ▼
GitHub autentica → API grava o cookie refresh_token → redireciona para /auth/callback
        ▼
/auth/callback           POST /api/auth/refresh  →  { accessToken, expiresIn }   (token vai para a MEMÓRIA)
        ▼
GET /api/me              (nome, avatar) → sessão "autenticada"
        ▼
Ao recarregar a página   a memória some → o app chama /api/auth/refresh de novo (restauração da sessão)
```

### 5.2 Regras

| # | Regra | Por quê |
|---|---|---|
| S-01 | O access token fica **só em uma variável em memória**. Nunca em `localStorage`, `sessionStorage`, cookie legível, URL ou log | Script malicioso (XSS) não consegue ler o que não está no armazenamento |
| S-02 | Só `/api/me/**` leva `Authorization: Bearer`. As rotas públicas (`/api/tickets`, `/api/profiles`) vão **sem** o cabeçalho, mesmo com o usuário logado; `refresh` e `logout` dependem do cookie (o navegador envia sozinho) | Documento 05, seção 18. Numa rota pública a API também valida o token que chegar: um token vencido transformaria o catálogo em 401 |
| S-03 | Resposta 401 com `code = TOKEN_EXPIRED`: renovar **uma vez** e repetir a requisição **uma vez**. Falhou de novo: sessão expirada. Sem laços | Evita loop infinito |
| S-04 | **Renovação em fila única (single-flight):** se várias requisições vencem juntas, só **uma** chamada a `/api/auth/refresh` acontece e todas esperam o mesmo resultado | O refresh token é **rotativo**: usar um token já usado derruba **todas** as sessões do usuário (documento 05). Duas chamadas simultâneas seriam tratadas como roubo. Pelo mesmo motivo, o `refresh` **nunca é repetido automaticamente** depois de erro de rede ou 5xx: se a API já rotacionou o token e a resposta se perdeu, insistir com o cookie antigo derruba as sessões |
| S-05 | A fila única vale também **entre abas**, com `navigator.locks` (Web Locks API) | Duas abas usam o mesmo cookie; sem trava, uma delas reutilizaria um token já rotacionado. A trava dura até a resposta chegar |
| S-06 | A restauração ao abrir o app acontece **uma única vez**, controlada por uma promessa guardada fora do React (não em um `useEffect` solto) | O modo estrito do React em desenvolvimento executa efeitos duas vezes, o que dispararia dois `refresh` e derrubaria a sessão |
| S-07 | `refresh` com 401 `INVALID_REFRESH_TOKEN` **sem sessão anterior** é normal (visitante sem cookie): estado "anônimo", sem erro na tela | Visitante não é erro |
| S-08 | `refresh` com 401 **depois de estar logado**: limpar a memória e o cache e ir para `/sessao-expirada` | Tela 09 do protótipo |
| S-09 | Logout: `POST /api/auth/logout`, limpar token e **todo o cache do TanStack Query**, ir para a home. O `logout` usa a mesma trava da S-05 | O cache guarda dados privados. Um `refresh` em andamento durante o logout poderia gravar um cookie novo e manter a sessão viva. As outras abas são avisadas por `BroadcastChannel`, sem token na mensagem: quem recebe só limpa o estado local e o cache e vai para a home, sem chamar `/api/auth/logout` de novo. Se a API não confirmar o logout, a sessão **continua** e a tela avisa: fingir que saiu deixaria o cookie válido |
| S-10 | Exclusão de conta: `DELETE /api/me` com `confirmUsername`; ao receber 204, chamar `POST /api/auth/logout` (o documento 05, seção 11, manda o front fazer isso) e ir para a home com um aviso | O cookie não é limpo pela rota de exclusão. Diferente da S-09, a sessão local termina **mesmo se o logout falhar**: a conta já não existe. O `DELETE` nunca é repetido sozinho |
| S-11 | Nada de dado sensível em `VITE_*`: **toda** variável `VITE_*` vai para o código público. O front não tem segredo nenhum (nem o client id do GitHub: quem fala com o GitHub é a API) | |

### 5.3 Cliente HTTP

Um único módulo (`shared/api`) com: base `/api`, `Content-Type` JSON, anexo do token, conversão de erro em `ApiError` (`status`, `code`, `message`, `path`, no formato do documento 05, seção 9), a regra S-03 e a fila S-04/S-05. As funcionalidades **só** falam com a API por esse módulo. TanStack Query: **sem nova tentativa automática** em 4xx (só em erro de rede ou 5xx, no máximo uma vez).

## 6. Telas, rotas da API e erros

| Tela (protótipo) | Rotas da API |
|---|---|
| 01 Home | nenhuma |
| 02 Catálogo, 11 Sem resultados | `GET /api/tickets` (visitante) ou `GET /api/me/tickets/available` (logado), com `difficulty`, `type`, `page`, `size` |
| 03, 04, 05 Detalhe (3 estados) | `GET /api/tickets/{id}`; se logado, `GET /api/me/tickets` para saber o estado; `POST /start`, `POST /complete`, `PUT /solution`, `POST /ci/refresh` em `/api/me/tickets/{id}` |
| 06, 10 Meus chamados | `GET /api/me/tickets?status=IN_PROGRESS` e `?status=COMPLETED` |
| 07 Perfil público | `GET /api/profiles/{username}` |
| 08 404, 09 Sessão expirada | nenhuma |
| 12 Erro no link da solução, 13 GitHub indisponível | respostas de erro do `complete` e `solution` |
| 14 Como funciona | nenhuma |
| 15 Excluir conta | `GET /api/me`, `DELETE /api/me`, `POST /api/auth/logout` |

### 6.1 Formatos das respostas

Lidos dos DTOs `...Response` do back-end. Nenhum campo é inventado; os tipos vão para `features/*/types.ts` (os comuns, para `shared/api`). Datas chegam como texto ISO 8601 em UTC.

```ts
type Difficulty   = 'EASY' | 'MEDIUM' | 'HARD';
type TicketType   = 'FEATURE' | 'BUG';
type TicketStatus = 'IN_PROGRESS' | 'COMPLETED';
type CiStatus     = 'PASSING' | 'FAILING' | 'UNAVAILABLE';

// POST /api/auth/refresh
type RefreshResponse = { accessToken: string; expiresIn: number };   // segundos

// GET /api/me
type UserResponse = { githubId: number; username: string; avatarUrl: string | null; name: string | null };

// item de GET /api/tickets e GET /api/me/tickets/available
type TicketSummaryResponse = {
  id: number; title: string; shortDescription: string;
  type: TicketType; difficulty: Difficulty; tags: string[];
};

// GET /api/tickets/{id}
type TicketDetailResponse = TicketSummaryResponse & { templateRepositoryUrl: string };

type PageResponse<T> = { content: T[]; page: number; size: number; totalElements: number; totalPages: number };

// GET /api/me/tickets (lista sem paginação) e as quatro ações (start, complete, solution, ci/refresh)
type UserTicketResponse = {
  ticketId: number; title: string; shortDescription: string;
  type: TicketType; difficulty: Difficulty; tags: string[];
  status: TicketStatus; startedAt: string;
  completedAt: string | null; solutionUrl: string | null;   // nulos enquanto IN_PROGRESS
  ciStatus: CiStatus | null; ciCheckedAt: string | null;    // idem
};

// GET /api/profiles/{username}
type ProfileResponse = {
  username: string; name: string | null; avatarUrl: string | null;
  stats: {
    totalCompleted: number;
    byDifficulty: Record<Difficulty, number>;   // sempre com as três chaves
    byType: Record<TicketType, number>;         // sempre com as duas chaves
    tags: string[];                             // em ordem alfabética
  };
  history: {                                    // concluídos, do mais recente ao mais antigo
    ticketId: number; title: string; difficulty: Difficulty; type: TicketType; tags: string[];
    startedAt: string; completedAt: string; durationSeconds: number;
    solutionUrl: string; ciStatus: CiStatus;
  }[];
};

// corpo de todo erro da API
type ApiErrorBody = { timestamp: string; status: number; code: string; message: string; path: string };
```

Corpos enviados: `{ solutionUrl }` (`complete` e `solution`; obrigatório, até 300 caracteres) e `{ confirmUsername }` (`DELETE /api/me`; a API ignora maiúsculas e espaços nas pontas).

Detalhes que mudam o comportamento das telas:

- `GET /api/me/tickets?status=IN_PROGRESS` vem do início mais recente ao mais antigo; `status=COMPLETED`, da conclusão mais recente à mais antiga.
- Na paginação, `page` começa em 0 e `size` vai de 1 a 50. `difficulty`, `type` ou `page` inválidos na URL dão 400: o front normaliza o que ler da URL antes de chamar.
- A espera do selo de CI conta a partir de `ciCheckedAt`: a tela pode desativar o botão até `ciCheckedAt` + 1 minuto, sem esperar o 429.
- `name` e `avatarUrl` podem ser nulos: a tela mostra o `username` e as iniciais.
- `GET /api/tickets/{id}` só devolve chamados **ativos**. Um chamado desativado que o usuário já iniciou dá 404 ali, mas continua em `GET /api/me/tickets` e ainda pode ser entregue. Nesse caso o detalhe é montado com o registro do usuário, **sem** o link do modelo (`UserTicketResponse` não tem `templateRepositoryUrl`).

### 6.2 Dados do protótipo que a API não tem

| Dado na imagem | Telas | O que a API oferece |
|---|---|---|
| Nome da empresa fictícia ("Mercadinho Rápido") | 02 a 07 (e "empresa em texto de apoio" no documento 07, seção 5) | Nada: o chamado não tem esse campo |
| "membro desde nov/2026" | 07 Perfil público | Nada: `User.createdAt` existe no banco, mas não está em `ProfileResponse` |

Decisão do Breno: os dois ficam **fora do MVP**. As telas são construídas sem eles.

### Mensagens por código de erro

Tom do documento 07: dizer o que houve e o que fazer.

| `code` | Onde aparece | Mensagem (proposta) | Ação |
|---|---|---|---|
| `INVALID_REPOSITORY_URL` | Entregar solução | O link não parece ser de um repositório do GitHub. Confira e cole de novo | Mantém o campo |
| `REPOSITORY_NOT_FOUND_OR_PRIVATE` | Entregar solução | Não encontramos esse repositório. Ele precisa ser público | Mantém o campo |
| `REPOSITORY_NOT_FROM_TEMPLATE` | Entregar solução | Esse repositório não foi criado a partir do modelo deste chamado. Use o botão "Use this template" e tente de novo | Link para o modelo |
| `GITHUB_UNAVAILABLE` | Entregar, editar, atualizar selo | O GitHub não respondeu agora. Tente de novo em alguns minutos | Botão de tentar de novo |
| `CI_REFRESH_TOO_SOON` | Atualizar selo | Espere um minuto para atualizar de novo | Botão desativado por um minuto |
| `TICKET_ALREADY_STARTED`, `TICKET_NOT_IN_PROGRESS`, `TICKET_NOT_COMPLETED` | Ações do detalhe | O estado deste chamado mudou. Atualizamos a tela | Recarrega os dados do chamado |
| `TICKET_CONCURRENT_UPDATE` | Editar link, atualizar selo | Houve duas alterações ao mesmo tempo. Tente de novo | Recarrega |
| `TICKET_NOT_FOUND` | Detalhe e ações | Chamado não encontrado | Tela 404 (nas ações: recarrega os dados do chamado) |
| `USER_NOT_FOUND` | Perfil | Perfil não encontrado | Tela 404 |
| `ACCOUNT_DELETION_NOT_CONFIRMED` | Excluir conta | O nome digitado não confere com o da conta | Mantém o campo |
| `VALIDATION_ERROR` | Entregar e editar o link | Confira o link e tente de novo | Mantém o campo |
| `TOKEN_EXPIRED`, `INVALID_TOKEN`, `INVALID_REFRESH_TOKEN` | Qualquer | Tratados pela sessão (seção 5), sem mensagem solta | |
| `INTERNAL_ERROR` | Ações do chamado | O servidor encontrou um erro. Tente de novo em instantes | Mantém a tela |
| `INTERNAL_ERROR` fora das ações do chamado, código desconhecido, erro de rede ou 5xx (inclusive resposta que não é JSON, como o 502 do repasse com o back-end dormindo) | Qualquer | Não conseguimos falar com o servidor. Tente de novo | Botão de tentar de novo |

A decisão é pelo `code`, nunca pelo texto de `message`, que pode mudar (documento 05).

## 7. Estados da interface

Toda tela que lê dados tem **carregando** (esqueleto, sem pulo de layout), **erro** (mensagem e botão de tentar de novo) e **vazio** (telas 10 e 11 do protótipo, quando existe). Botões de ação ficam desativados durante a chamada, para impedir clique duplo.

## 8. Design em código

O documento 07 vira o **tema do Tailwind** (e só ele). Cor, fonte, raio e espaçamento **nunca** são escritos soltos em componentes.

| Token | Valor | Uso |
|---|---|---|
| `cream` | `#F6EFE3` | Fundo da página |
| `paper` | `#FFFAF2` | Cartões e campos |
| `beige` | `#D9CFBD` | Bordas |
| `navy` | `#1B1A2E` | Texto, botão primário |
| `orange` | `#FF7A1A` | Ação de destaque (no máximo um por tela) |
| `orange-dark` | `#D9580A` | Texto de destaque sobre creme |
| `yellow-soft` | `#FFE6A3` | Formas de apoio |
| níveis e CI | tabela da seção 3 do documento 07 | `LevelChip` e `CiBadge` |
| cores de apoio | tabela "Cores de apoio" do documento 07 | Texto de apoio, tags, etapas, ação destrutiva |
| Fontes | Plus Jakarta Sans (texto), JetBrains Mono (tags, tipo, CI) | |
| Raios | 20 px cartões, 12 px botões e campos, pílula nos chips | |

Em janelas a partir de 1024 px, a fonte base sobe para 125% e o layout inteiro cresce junto (documento 07, seção 6).

Sem sombras. Contraste: laranja `#FF7A1A` nunca como cor de texto sobre creme. Os componentes de `shared/ui` seguem a tabela de componentes do documento 07 (seção 5).

**Acessibilidade (mínimo):** HTML semântico, foco visível, rótulo em todo campo, botão é `button` e link é `a`, texto alternativo nas imagens, navegação por teclado nas ações principais.

## 9. Desenvolvimento e produção

**Desenvolvimento.** O Vite serve o front em `localhost:5173` e faz **proxy** de `/api`, `/oauth2` e `/login` para `localhost:8080`, com `changeOrigin: true`: sem isso, a API montaria o `redirect_uri` do OAuth com a porta 5173, diferente da cadastrada no GitHub. Para o navegador é um site só, então não há CORS e o cookie funciona. O OAuth App de desenvolvimento mantém o callback `http://localhost:8080/login/oauth2/code/github`, e a API redireciona para `app.frontend.redirect-url` (`http://localhost:5173/auth/callback`). Há também o modo `dev:mock`, que usa a API simulada (MSW) para ver todos os estados das telas sem back-end.

**Produção.** O front vai para a Vercel, com `frontend/` como diretório raiz. O `vercel.json` faz três coisas: repassa `/api/*`, `/oauth2/*` e `/login/*` para o back-end no Railway (*rewrite*, o navegador continua falando só com o domínio da Vercel), devolve `index.html` para as rotas do React, e define cabeçalhos de segurança (incluindo uma política de conteúdo restritiva). Também desliga o cache da Vercel nas três rotas repassadas (`x-vercel-enable-rewrite-caching: 0`), porque as respostas podem ser de um usuário específico. O back-end é `https://chama-o-dev-production.up.railway.app`. A política não permite `data:`, por isso o build não embute arquivos no código (`assetsInlineLimit: 0`). O teste `frontend/tooling/vercel.test.ts` guarda essas regras. Como o front e a API ficam no mesmo site, o CORS continua **desligado** (decisão da Fase 10).

Ajustes no back-end/variáveis para a produção (manuais, item 13.16):
- OAuth App de produção: callback `https://<domínio-da-vercel>/login/oauth2/code/github`.
- `FRONTEND_REDIRECT_URL = https://<domínio-da-vercel>/auth/callback`.
- A URL de retorno do OAuth que o Spring monta depende do host da requisição. Se o repasse da Vercel não preservar o host original, o login falha com `redirect_uri` incorreto. Por isso essa URL deve poder ser fixada por variável de ambiente, em vez de depender dos cabeçalhos. Em produção, defina `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_REDIRECTURI = https://<domínio-da-vercel>/login/oauth2/code/github`. Não precisou mudar o código: `FixedRedirectUriIntegrationTest` confirma que a variável vale mais que o host da requisição.

## 10. Testes

| Nível | Ferramenta | O que cobre |
|---|---|---|
| Componentes | Vitest + Testing Library | Chips, card, campos, estados |
| Sessão e cliente HTTP | Vitest + MSW | Renovação em fila única, expiração, restauração, logout, e o caminho do erro e do ataque (duas requisições vencendo juntas devem gerar **uma** renovação) |
| Telas | Vitest + Testing Library + MSW | Cada estado do detalhe, cada mensagem de erro, filtros do catálogo na URL |
| Fim a fim | Playwright | Capturas para comparar com `docs/telas/` e 2 testes de fumaça (`e2e/`, API respondida no próprio navegador) |

Portão de qualidade: `npm --prefix frontend run verify` = lint + tipos + testes + build + testes de fumaça, verde antes de cada commit. Precisa do Chromium do Playwright (`npx playwright install chromium`, dentro de `frontend/`).

## 11. Decisões

| # | Decisão |
|---|---|
| F-01 | React + TypeScript + Vite, em `frontend/` no mesmo repositório |
| F-02 | Tailwind CSS com o tema do documento 07 como única fonte de cores, fontes e raios |
| F-03 | TanStack Query para dados da API; sem biblioteca global de estado |
| F-04 | Access token só em memória; refresh em cookie `HttpOnly` |
| F-05 | Renovação em fila única, também entre abas (`navigator.locks`) |
| F-06 | Mesmo site em desenvolvimento (proxy do Vite) e em produção (*rewrite* da Vercel); CORS desligado |
| F-07 | Fontes hospedadas no próprio projeto, sem servidor de terceiros |
| F-08 | Filtros e página do catálogo na URL |
| F-09 | Mensagens decididas pelo `code` do erro, nunca pelo texto |
| F-10 | Sem renderização de HTML vindo da API; links externos com `rel="noopener noreferrer"` e só para `https://github.com/` |
| F-11 | Nenhum segredo no front-end; `VITE_*` é público |
| F-12 | Dependência nova só com justificativa e OK do Breno; `package-lock.json` versionado; `npm ci` nos scripts e no CI |

## 12. Em aberto

- Endereço estável do back-end no Railway para o *rewrite* da Vercel (domínio próprio ou a URL gerada).
- Fora do MVP (item 12.06): filtro por tag no catálogo, modo escuro, nome da empresa fictícia e "membro desde" (seção 6.2).

## Histórico

| Data | Mudança |
|---|---|
| 2026-12-29 | Versão inicial |
| 2026-12-29 | Revisão contra o back-end (item 13.01): formatos das respostas, dados que faltam na API e ajustes nas regras de sessão |
| 2026-12-30 | Versões dos pacotes registradas (item 13.02) |
