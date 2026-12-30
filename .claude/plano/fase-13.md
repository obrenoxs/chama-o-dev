# Fase 13: front-end (branch do bloco A: `feat/frontend-foundation`)

Objetivo: implementar as telas aprovadas (`docs/telas/`, documentos 06 e 07) consumindo a API, com a arquitetura do `docs/08-arquitetura-front-end.md`.

A fase é dividida em **3 blocos**, cada um com a sua branch e o seu Pull Request. `/implementar-fase 13` trabalha só no **primeiro bloco que ainda tem item sem commit** (use o `git log`) e para no fim dele; depois vem `/fechar-fase 13`, o merge do Breno e a volta ao `/implementar-fase 13` para o bloco seguinte.

| Bloco | Branch | Itens |
|---|---|---|
| A. Fundação | `feat/frontend-foundation` | 13.01 a 13.06 |
| B. Telas | `feat/frontend-screens` | 13.07 a 13.12 |
| C. Qualidade e entrega | `feat/frontend-delivery` | 13.13 a 13.17 |

## Estado inicial
- Fases 0 a 10 concluídas; backend publicado no Railway (teste de 5 dias). Fase 11 (piloto dos chamados) corre em paralelo e **não** depende desta.
- Protótipo: 15 imagens em `docs/telas/` (01-home ... 15-excluir-conta), logos em `docs/identidade/`.
- Para cada bloco: `git switch main && git pull && git switch -c <branch do bloco>`.
- O desenvolvimento usa o back-end **local** (`docker compose up -d` e `./mvnw spring-boot:run`) ou o modo `dev:mock` (API simulada). **Nada** depende do Railway até o item 13.16.

## Decisões já tomadas
1. **Stack e organização** conforme o `docs/08` (decisões F-01 a F-12): React + TypeScript (estrito) + Vite, React Router, TanStack Query, Tailwind CSS, Vitest + Testing Library + MSW, Playwright, ESLint; código em `frontend/`, organizado por funcionalidade e depois por camada.
2. **Versões:** confira as versões estáveis atuais **na documentação oficial** de cada pacote (nunca de memória), fixe e registre no `docs/08`. Se algum pacote não tiver versão estável compatível com as outras, **pare e avise** o Breno.
3. **Dependências:** só as do `docs/08`. Qualquer pacote extra: justifique em uma frase e **espere o OK do Breno**. `package-lock.json` é versionado; scripts e CI usam `npm ci`.
4. **Comando de verificação:** `npm --prefix frontend run verify` (lint, tipos, testes e build) verde antes de cada commit, no lugar do `./mvnw verify` nos itens de front. Use sempre `npm --prefix frontend ...` (as permissões do projeto são escritas para esse formato).
5. **Idioma:** código e nomes em inglês; **textos da interface em português do Brasil**, no tom do documento 07 (verbo primeiro nos botões, sem ponto final em rótulos, erros dizem o que houve e o que fazer).
6. **Fidelidade ao protótipo:** cada tela é conferida com `/conferir-tela` contra a imagem de `docs/telas/`. Cor, fonte, raio e espaçamento só vêm do tema (nada de valor solto nos componentes).
7. **Segurança da sessão** (`docs/08`, seção 5, regras S-01 a S-11): token só em memória, renovação em fila única também entre abas, restauração única ao abrir, limpeza de cache no logout, nada em `localStorage`, nenhum token em log, nenhum segredo em `VITE_*`. Itens **[SENSÍVEL]**: 13.05, 13.06, 13.09, 13.12.
8. **Formatos da API:** leia os DTOs `...Response` do back-end e tipifique no front. **Não invente campos.** Se faltar algum dado que a tela precisa, **pare e avise** o Breno (pode exigir mudança no back-end).
9. **API simulada (MSW):** as simulações ficam em `frontend/src/test/` e servem aos testes e ao modo `npm --prefix frontend run dev:mock`. Os dados simulados cobrem todos os estados das telas, incluindo os erros do `docs/05`, seção 9.
10. **CI do front:** workflow **separado** `frontend-ci.yml` (só em mudanças dentro de `frontend/`: `npm ci` e `npm run verify`). O `ci.yml` do back-end **não** é alterado.
11. **Tema primeiro:** tokens, componentes base e vitrine antes de qualquer tela, para que as telas saiam fiéis e sem retrabalho.
12. **Entrega:** a tag `mvp` só depois do deploy validado e do merge; o Claude Code apenas prepara o comando.

## Bloco A: fundação (branch `feat/frontend-foundation`)

### 13.01 Revisar e registrar a arquitetura do front-end
O arquivo `docs/08-arquitetura-front-end.md` já vem rascunhado. Confira cada afirmação contra o código do back-end (rotas e erros do `docs/05`, DTOs reais, `app.frontend.redirect-url`, regras de cookie e refresh). Corrija o que divergir, preencha os formatos reais das respostas (campos de cada `...Response`) na seção 6 e ligue o documento no `README.md` e no `CLAUDE.md` (se ainda não estiver). Aponte qualquer divergência entre o doc 08 e o back-end **ao Breno** no relatório.
Commit: `docs: add front-end architecture`

### 13.02 Projeto base (Vite, React, TypeScript, Tailwind, testes)
Crie `frontend/` com os pacotes do `docs/08`, TypeScript estrito, ESLint (com regras de acessibilidade), Vitest, Testing Library, MSW (modo `dev:mock`), proxy do Vite (`/api`, `/oauth2`, `/login` para `localhost:8080`), scripts `dev`, `dev:mock`, `build`, `lint`, `typecheck`, `test`, `verify`, `screenshot` (captura de tela com Playwright, usada pelo `/conferir-tela`; instalar o navegador do Playwright pede a aprovação do Breno), a estrutura de pastas do `docs/08` (seção 3), `.gitignore` do front e o `frontend-ci.yml`. A página inicial pode ser provisória. Instalar pacotes pede a aprovação do Breno.
Commit: `feat(frontend): scaffold vite react typescript project`

### 13.03 Tema e identidade (tokens, fontes, logos)
O documento 07 em código: cores, fontes (`@fontsource`, sem servidor externo), raios e espaçamento como tema do Tailwind; estilos globais; favicon e logos copiados de `docs/identidade/` para `frontend/public` e `src/assets`. Teste simples que garanta que os tokens existem e que o contraste do texto sobre creme cumpre a regra do doc 07.
Commit: `feat(frontend): add design tokens and brand assets`

### 13.04 Componentes de UI base
`Button` (primário, destaque, secundário), `Card`, `LevelChip`, `CiBadge`, `TypeLabel` (mono), `TagPill`, `Field`, `Segmented` (filtro em segmentos), `Pagination`, `Skeleton`, `ErrorMessage`, `EmptyState`, `TicketCard` e esqueleto do layout (`Header`, `Footer`). Uma página de vitrine **só em desenvolvimento** (`/dev/ui`) mostra todos os componentes e estados. Testes de componentes (estados, acessibilidade básica, regra de no máximo um destaque por tela quando aplicável). Siga a tabela de componentes do doc 07, seção 5.
Commit: `feat(frontend): add base ui components`

### 13.05 [SENSÍVEL] Cliente HTTP e sessão
`shared/api` (cliente, `ApiError`, anexo do token) e `features/auth` (provedor de sessão, hook `useSession`). Implemente **todas** as regras S-01 a S-11 do `docs/08`: token em memória, S-03 (um refresh e uma repetição), **S-04 e S-05** (renovação em fila única, inclusive entre abas com `navigator.locks`), **S-06** (restauração única, imune ao modo estrito do React), S-07 e S-08. TanStack Query sem retry em 4xx.
Testes obrigatórios (MSW): duas requisições que vencem juntas geram **uma** chamada a `/api/auth/refresh`; refresh falho leva à sessão expirada; visitante sem cookie vira "anônimo" sem erro; restauração roda uma vez mesmo com o efeito executado duas vezes; nenhum token aparece em log ou no armazenamento do navegador; logout limpa o cache.
Apresente o plano e espere o OK do Breno antes de editar.
Commit: `feat(frontend): add http client and session handling`

### 13.06 [SENSÍVEL] Login com GitHub, rotas protegidas e telas de erro
Botão "Entrar com GitHub" (navegação de página para `/oauth2/authorization/github`), `/auth/callback` (erro `?error=login_failed` com mensagem e nova tentativa; sucesso: `refresh`, `GET /api/me`, volta ao caminho de origem), logout, `ProtectedRoute` com retorno ao ponto de origem, `/sessao-expirada` (tela 09) e 404 (tela 08). Teste manual do login real contra o back-end local fica com o Breno.
Commit: `feat(frontend): add github login and protected routes`

## Bloco B: telas (branch `feat/frontend-screens`)

Em **cada** item de tela: implementar, testar (todos os estados com MSW), rodar `/conferir-tela` contra a imagem do protótipo e registrar no relatório a tabela de diferenças que sobraram.

### 13.07 Home e "Como funciona"
Telas 01 e 14. Layout com círculos de fundo, título com a frase em laranja escuro, números do projeto, cartão de entrada ("Entrar com GitHub" e "ver o catálogo sem entrar"). Cabeçalho com Catálogo e Como funciona; logado, mostra o usuário e o logout.
Commit: `feat(frontend): add home and how-it-works pages`

### 13.08 Catálogo
Telas 02 e 11. Grade de `TicketCard` (3 por linha no desktop), filtro de nível em segmentos (sempre um selecionado, padrão fácil), filtro de tipo opcional, paginação de 10 em 10, **estado na URL**, visitante usa `/api/tickets` e logado `/api/me/tickets/available`, estado vazio "sem resultados", carregando e erro.
Commit: `feat(frontend): add catalog page`

### 13.09 [SENSÍVEL] Detalhe do chamado e ações
Telas 03, 04, 05 e 12, 13. Estado vem de `GET /api/me/tickets` (e do chamado). Disponível: Iniciar chamado (exige login) e Ver repositório modelo. Em andamento: jornada em 3 etapas e campo do link, Entregar solução. Concluído: Editar link e Atualizar selo (botão desativado por um minuto após `CI_REFRESH_TOO_SOON`). Mensagens por `code` conforme a tabela do `docs/08`, seção 6. Links externos só para `https://github.com/` com `rel="noopener noreferrer"`; nenhum HTML vindo da API é renderizado.
Apresente o plano e espere o OK do Breno antes de editar.
Commit: `feat(frontend): add ticket detail and progress actions`

### 13.10 Meus chamados
Telas 06 e 10. Em andamento em cards com Continuar; concluídos em lista compacta com selo de CI e data; estado vazio.
Commit: `feat(frontend): add my tickets page`

### 13.11 Perfil público
Tela 07. Cartão de topo (avatar, nome, usuário, membro desde, Ver no GitHub, números), nuvem de conceitos praticados e lista de concluídos com selo de CI e link da solução. 404 para perfil inexistente. Nenhum `id` interno aparece.
Commit: `feat(frontend): add public profile page`

### 13.12 [SENSÍVEL] Exclusão de conta
Tela 15. Confirmação digitando o nome de usuário; `DELETE /api/me`; no 204, `POST /api/auth/logout`, limpeza de sessão e cache, volta à home com aviso. Erro `ACCOUNT_DELETION_NOT_CONFIRMED` na tela. O botão destrutivo só habilita com o texto digitado igual.
Apresente o plano e espere o OK do Breno antes de editar.
Commit: `feat(frontend): add account deletion flow`

## Bloco C: qualidade e entrega (branch `feat/frontend-delivery`)

### 13.13 Estados, acessibilidade e responsividade
Revise carregando, erro e vazio de **todas** as telas; layouts de tablet e celular (grade 3, 2 e 1 colunas; cabeçalho que se adapta); foco visível, rótulos, navegação por teclado nas ações principais, contraste. Conferência final das 15 telas com `/conferir-tela`, em desktop e celular.
Commit: `feat(frontend): polish states, accessibility and responsiveness`

### 13.14 Testes de fumaça fim a fim
2 testes Playwright com a API simulada: (1) visitante abre o catálogo, filtra e abre um detalhe; (2) usuário simulado inicia e entrega um chamado e vê o selo. Entram no `verify` apenas se rodarem de forma estável; senão ficam em script separado `test:e2e`, documentado.
Commit: `test(frontend): add end-to-end smoke tests`

### 13.15 Configuração de deploy (Vercel)
`frontend/vercel.json` com: *rewrite* de `/api/*`, `/oauth2/*` e `/login/*` para o back-end (URL como **marcador** a preencher; o endereço real é uma decisão do Breno), retorno de `index.html` para as rotas do React e cabeçalhos de segurança (política de conteúdo restritiva, `X-Content-Type-Options`, `Referrer-Policy`, `frame-ancestors`). Ajuste no back-end, **se ainda não existir**: permitir fixar o `redirect_uri` do OAuth por variável de ambiente (`docs/08`, seção 9), com teste. Atualize `docs/08`, `docs/03` e o `README.md` com a arquitetura final.
Commit: `build(frontend): add vercel deployment config`

### 13.16 [BRENO] Publicar e validar
Sem commit. O Claude Code escreve o roteiro em `.claude/relatorios/fase-13/13.16-roteiro.md` e o Breno executa:
1. Projeto na Vercel apontando para o repositório, diretório raiz `frontend`, sem variáveis secretas.
2. Preencher o endereço do back-end no `vercel.json` (commit pequeno à parte, se necessário).
3. No Railway: `FRONTEND_REDIRECT_URL = https://<domínio>/auth/callback` (e o `redirect_uri` fixo, se houver); no OAuth App de produção do GitHub: callback `https://<domínio>/login/oauth2/code/github`.
4. Teste real: login, iniciar e entregar um chamado, perfil público, exclusão de conta com uma conta de teste.
5. Conferir o custo em Usage no Railway. Lembrete: o back-end do teste de 5 dias pode já ter sido desligado; ressubir é parte deste item.

### 13.17 [BRENO] Tag `mvp`
Depois do merge e do deploy validado. O Claude Code só prepara os comandos (`git tag -a mvp -m "..."` e `git push origin mvp`).

## Fechamento de cada bloco
`/fechar-fase 13` ao final do bloco: confere `npm --prefix frontend run verify` (e `./mvnw verify` se o back-end foi tocado), atualiza a documentação, sobe a branch e prepara o PR. O merge é do Breno, com "Create a merge commit", depois do CI verde (o `frontend-ci.yml` e o `ci.yml`).
