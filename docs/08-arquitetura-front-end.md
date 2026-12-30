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

**Versões:** na hora do scaffold (item 13.02), o Claude Code confere as versões estáveis atuais na documentação oficial de cada pacote, fixa-as e registra aqui. Nenhum número é assumido de memória.

## 3. Onde fica e como se organiza

O front-end mora em `frontend/`, dentro deste repositório. A organização espelha a do back-end: **por funcionalidade primeiro, depois por camada**.

```
frontend/
├── package.json, package-lock.json   (o lock é versionado)
├── vite.config.ts, tsconfig*.json, eslint.config.*
├── index.html
├── public/                           favicon e logos (de docs/identidade)
├── scripts/                          capturas de tela (Playwright)
└── src/
    ├── main.tsx
    ├── app/                          App, rotas, provedores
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

Regras de dependência (como no back-end): uma funcionalidade **não importa** de outra; o que for comum sobe para `shared/`. `shared/` nunca importa de `features/`.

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

Rota protegida sem sessão: leva ao login e **volta** para onde o usuário estava (só o caminho, nunca dado sensível).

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
| S-02 | `/api/me/**` leva `Authorization: Bearer`; `refresh` e `logout` dependem do cookie (o navegador envia sozinho) | Documento 05, seção 18 |
| S-03 | Resposta 401 com `code = TOKEN_EXPIRED`: renovar **uma vez** e repetir a requisição **uma vez**. Falhou de novo: sessão expirada. Sem laços | Evita loop infinito |
| S-04 | **Renovação em fila única (single-flight):** se várias requisições vencem juntas, só **uma** chamada a `/api/auth/refresh` acontece e todas esperam o mesmo resultado | O refresh token é **rotativo**: usar um token já usado derruba **todas** as sessões do usuário (documento 05). Duas chamadas simultâneas seriam tratadas como roubo |
| S-05 | A fila única vale também **entre abas**, com `navigator.locks` (Web Locks API) | Duas abas usam o mesmo cookie; sem trava, uma delas reutilizaria um token já rotacionado |
| S-06 | A restauração ao abrir o app acontece **uma única vez**, controlada por uma promessa guardada fora do React (não em um `useEffect` solto) | O modo estrito do React em desenvolvimento executa efeitos duas vezes, o que dispararia dois `refresh` e derrubaria a sessão |
| S-07 | `refresh` com 401 `INVALID_REFRESH_TOKEN` **sem sessão anterior** é normal (visitante sem cookie): estado "anônimo", sem erro na tela | Visitante não é erro |
| S-08 | `refresh` com 401 **depois de estar logado**: limpar a memória e o cache e ir para `/sessao-expirada` | Tela 09 do protótipo |
| S-09 | Logout: `POST /api/auth/logout`, limpar token e **todo o cache do TanStack Query**, ir para a home | O cache guarda dados privados |
| S-10 | Exclusão de conta: `DELETE /api/me` com `confirmUsername`; ao receber 204, chamar `POST /api/auth/logout` (o documento 05, seção 11, manda o front fazer isso) e ir para a home com um aviso | O cookie não é limpo pela rota de exclusão |
| S-11 | Nada de dado sensível em `VITE_*`: **toda** variável `VITE_*` vai para o código público. O front não tem segredo nenhum (nem o client id do GitHub: quem fala com o GitHub é a API) | |

### 5.3 Cliente HTTP

Um único módulo (`shared/api`) com: base `/api`, `Content-Type` JSON, anexo do token, conversão de erro em `ApiError` (`status`, `code`, `message`, `path`, no formato do documento 05, seção 9), a regra S-03 e a fila S-04/S-05. As funcionalidades **só** falam com a API por esse módulo. TanStack Query: **sem nova tentativa automática** em 4xx (só em erro de rede ou 5xx, no máximo uma vez).

## 6. Telas, rotas da API e erros

| Tela (protótipo) | Rotas da API |
|---|---|
| 01 Home | nenhuma (só números fixos do projeto) |
| 02 Catálogo, 11 Sem resultados | `GET /api/tickets` (visitante) ou `GET /api/me/tickets/available` (logado), com `difficulty`, `type`, `page`, `size` |
| 03, 04, 05 Detalhe (3 estados) | `GET /api/tickets/{id}`; se logado, `GET /api/me/tickets` para saber o estado; `POST /start`, `POST /complete`, `PUT /solution`, `POST /ci/refresh` em `/api/me/tickets/{id}` |
| 06, 10 Meus chamados | `GET /api/me/tickets?status=IN_PROGRESS` e `?status=COMPLETED` |
| 07 Perfil público | `GET /api/profiles/{username}` |
| 08 404, 09 Sessão expirada | nenhuma |
| 12 Erro no link da solução, 13 GitHub indisponível | respostas de erro do `complete` e `solution` |
| 14 Como funciona | nenhuma |
| 15 Excluir conta | `GET /api/me`, `DELETE /api/me`, `POST /api/auth/logout` |

Os **formatos exatos** de cada resposta (campos) são lidos no código do back-end (DTOs `...Response`) no item 13.01 e registrados em `frontend/src/features/*/types.ts`. Nenhum campo é inventado.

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
| `TICKET_NOT_FOUND` | Detalhe | Chamado não encontrado | Tela 404 |
| `USER_NOT_FOUND` | Perfil | Perfil não encontrado | Tela 404 |
| `ACCOUNT_DELETION_NOT_CONFIRMED` | Excluir conta | O nome digitado não confere com o da conta | Mantém o campo |
| `TOKEN_EXPIRED`, `INVALID_TOKEN`, `INVALID_REFRESH_TOKEN` | Qualquer | Tratados pela sessão (seção 5), sem mensagem solta | |
| Erro de rede ou 5xx | Qualquer | Não conseguimos falar com o servidor. Tente de novo | Botão de tentar de novo |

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
| Fontes | Plus Jakarta Sans (texto), JetBrains Mono (tags, tipo, CI) | |
| Raios | 20 px cartões, 12 px botões e campos, pílula nos chips | |

Sem sombras. Contraste: laranja `#FF7A1A` nunca como cor de texto sobre creme. Os componentes de `shared/ui` seguem a tabela de componentes do documento 07 (seção 5).

**Acessibilidade (mínimo):** HTML semântico, foco visível, rótulo em todo campo, botão é `button` e link é `a`, texto alternativo nas imagens, navegação por teclado nas ações principais.

## 9. Desenvolvimento e produção

**Desenvolvimento.** O Vite serve o front em `localhost:5173` e faz **proxy** de `/api`, `/oauth2` e `/login` para `localhost:8080`. Para o navegador é um site só, então não há CORS e o cookie funciona. O OAuth App de desenvolvimento mantém o callback `http://localhost:8080/login/oauth2/code/github`, e a API redireciona para `app.frontend.redirect-url` (`http://localhost:5173/auth/callback`). Há também o modo `dev:mock`, que usa a API simulada (MSW) para ver todos os estados das telas sem back-end.

**Produção.** O front vai para a Vercel, com `frontend/` como diretório raiz. O `vercel.json` faz três coisas: repassa `/api/*`, `/oauth2/*` e `/login/*` para o back-end no Railway (*rewrite*, o navegador continua falando só com o domínio da Vercel), devolve `index.html` para as rotas do React, e define cabeçalhos de segurança (incluindo uma política de conteúdo restritiva). Como o front e a API ficam no mesmo site, o CORS continua **desligado** (decisão da Fase 10).

Ajustes no back-end/variáveis para a produção (manuais, item 13.16):
- OAuth App de produção: callback `https://<domínio-da-vercel>/login/oauth2/code/github`.
- `FRONTEND_REDIRECT_URL = https://<domínio-da-vercel>/auth/callback`.
- A URL de retorno do OAuth que o Spring monta depende do host da requisição. Se o repasse da Vercel não preservar o host original, o login falha com `redirect_uri` incorreto. Por isso o Claude Code deve permitir fixar essa URL por configuração (variável de ambiente), em vez de depender dos cabeçalhos.

## 10. Testes

| Nível | Ferramenta | O que cobre |
|---|---|---|
| Componentes | Vitest + Testing Library | Chips, card, campos, estados |
| Sessão e cliente HTTP | Vitest + MSW | Renovação em fila única, expiração, restauração, logout, e o caminho do erro e do ataque (duas requisições vencendo juntas devem gerar **uma** renovação) |
| Telas | Vitest + Testing Library + MSW | Cada estado do detalhe, cada mensagem de erro, filtros do catálogo na URL |
| Fim a fim | Playwright | Capturas para comparar com `docs/telas/` e 1 a 2 testes de fumaça |

Portão de qualidade: `npm --prefix frontend run verify` = lint + tipos + testes + build, verde antes de cada commit.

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

- Versões exatas dos pacotes (item 13.02).
- Endereço estável do back-end no Railway para o *rewrite* da Vercel (domínio próprio ou a URL gerada).
- Fora do MVP (item 12.06): filtro por tag no catálogo e modo escuro.

## Histórico

| Data | Mudança |
|---|---|
| 2026-12-29 | Versão inicial |
