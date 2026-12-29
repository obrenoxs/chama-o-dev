# Fase 7: progress (branch `feat/progress`)

Objetivo: o coração do domínio. Iniciar, concluir, editar o link da solução e atualizar o selo de CI de um chamado, respeitando RN-06, RN-09 a RN-22, RN-24 a RN-29 e RN-33 e RN-41 (`docs/03`), o modelo do `docs/04` (seções 3.4, 4, 5, 6 e 7) e o `docs/05` (seções 3, 7.2, 8, 9, 11 e 23 a 29).

## Estado inicial
- Fases 0 a 6 concluídas e mescladas. O código existente que esta fase usa:
  - `user`: `User`, `UserService` (e o padrão `UserWriter` para transações curtas: **leia antes de fazer o `UserTicketWriter`**).
  - `ticket`: `Ticket` (id vem do `chamado.yml`, `getTemplateRepositoryUrl()`, tags), `TicketService`, `TicketRepository`, enums `Difficulty` e `TicketType` em `ticket.enums`, `PageResponse`, `TicketSummaryResponse`.
  - `github`: `GitHubService.getRepository(GitHubRepositoryRef)` devolve `GitHubRepositoryInfo(fullName, isPrivate, defaultBranch, templateFullName, isTemplate)`; `getLatestCompletedRun(ref, branch)` devolve `Optional<GitHubWorkflowRun(status, conclusion)>`; `GitHubRepositoryRef.parse(url)`; exceções `InvalidRepositoryUrlException`, `RepositoryNotFoundException`, `GitHubUnavailableException`.
  - `shared`: `BusinessException(HttpStatus, code, message)`, `GlobalExceptionHandler`, `AuthenticatedUser(id, username)` (use `@AuthenticationPrincipal`).
  - Os pacotes `progress.{controller,dto,entity,repository,service}` existem só com `package-info.java`. Crie `progress.enums` com `package-info.java` e confira se o `ArchitectureTest` aceita o pacote (como já aceita `ticket.enums`).
- Comece criando a branch: `git switch main && git pull && git switch -c feat/progress`.
- A tabela do usuário é `app_user`. Migrações existentes: V1, V2, V3. A nova é **V4**.

## Decisões já tomadas (não reabra; implemente assim)
1. **Estado:** só `IN_PROGRESS` e `COMPLETED` são persistidos. `AVAILABLE` é "não existe registro" e nunca é gravado (M-02). Enums gravados como `STRING` (M-05). Datas em `Instant` (M-04).
2. **A entidade se protege:** `UserTicket` não tem setters. Métodos recebem `Instant now` (não use `Instant.now()` dentro da entidade). Estado inválido lança `IllegalStateException`; o service **checa antes** para devolver o código de API correto, e a entidade é a última barreira.
3. **Códigos de erro:** os do `docs/05` seção 9, mais um novo: `TICKET_CONCURRENT_UPDATE` (409), quando o `@Version` detecta duas edições simultâneas na edição do link ou na atualização do selo.
4. **Não existe registro do usuário para o chamado** em `complete`, `solution` ou `ci/refresh`: 404 `TICKET_NOT_FOUND`. **Existe, mas no estado errado:** 409 `TICKET_NOT_IN_PROGRESS` (complete) ou `TICKET_NOT_COMPLETED` (solution e ci/refresh).
5. **Chamado inativo:** não pode ser iniciado (404), mas quem já o iniciou ainda pode concluí-lo, editá-lo e vê-lo no histórico (RN-11).
6. **Concluir duas vezes ao mesmo tempo:** o perdedor recebe 409 `TICKET_NOT_IN_PROGRESS` (seja pela checagem de estado ou pelo `@Version`).
7. **Iniciar duas vezes ao mesmo tempo:** o perdedor recebe 409 `TICKET_ALREADY_STARTED`, vindo da violação de unicidade do banco, **traduzida fora da transação** (uma exceção dentro de `@Transactional` marca a transação para rollback).
8. **Link normalizado:** guarda-se `https://github.com/<owner>/<repo>`, sem `.git` e sem barra final. Reenviar o mesmo link na edição é aceito (reconsulta o CI).
9. **CI na conclusão e na edição:** qualquer falha ao ler o CI (`GitHubUnavailableException`, `RepositoryNotFoundException` ou lista vazia) vira `UNAVAILABLE` e nunca bloqueia (RN-28). Loga um `warn` sem dados sensíveis.
10. **Atualizar o selo (`ci/refresh`):** são **duas** chamadas ao GitHub (o `default_branch` não é guardado, então precisa de `getRepository` antes de ler o CI). Se o GitHub falhar em qualquer uma: mantém o valor anterior e responde 503. Se o repositório sumiu ou ficou privado (`RepositoryNotFoundException`) ou o CI vier vazio: grava `UNAVAILABLE` e `ciCheckedAt = agora`, 200. O intervalo de 1 minuto é uma constante (`Duration.ofMinutes(1)`); `ciCheckedAt + 1 min` depois de `agora` = 429.
11. **Comparação do template (RN-22):** converte o `templateRepositoryUrl` do chamado com `GitHubRepositoryRef.parse` e compara `owner/repo` com `templateFullName`, **sem diferenciar maiúsculas**. `templateFullName` nulo = `REPOSITORY_NOT_FROM_TEMPLATE`. Se o `templateRepositoryUrl` do chamado for inválido, é erro de dados: lance `IllegalStateException` (vira 500), nunca 422.
12. **Ordem das validações de `complete`:** estado (404/409) → link (422 `INVALID_REPOSITORY_URL`) → repositório (404 do GitHub ou privado = 422 `REPOSITORY_NOT_FOUND_OR_PRIVATE`; template errado = 422 `REPOSITORY_NOT_FROM_TEMPLATE`; GitHub fora = 503) → CI → transação final.
13. **Nenhuma chamada ao GitHub dentro de transação** (A-30). Ler o contexto em uma transação curta de leitura, devolvendo **tipos simples** (records com ids, URLs, estado), nunca entidades `LAZY` soltas (`open-in-view` está desligado). A transação final recarrega o `UserTicket`, confere o estado de novo e grava.
14. **Listagens:** `available` devolve `PageResponse<TicketSummaryResponse>` (mesmo formato do catálogo, ordenação por `id`, tamanho padrão 10, `difficulty` obrigatório e `type` opcional, com a mesma validação e os mesmos erros 400 do `TicketController`). `GET /api/me/tickets` devolve uma **lista simples** (sem paginação no MVP) de `UserTicketResponse`, ordenada por `startedAt` decrescente quando sem filtro; com `status=COMPLETED`, por `completedAt` decrescente. Evite N+1 com `join fetch` das tags.
15. **Query de disponíveis:** `NOT EXISTS` sobre `UserTicket`, só chamados ativos. **Não** use `(:type is null or t.type = :type)`: o Hibernate 7 com PostgreSQL pode falhar ao inferir o tipo do parâmetro nulo. Faça duas consultas, como o `TicketRepository` já faz.
16. **RN-06:** nenhuma rota recebe o id do usuário. O usuário vem sempre do `@AuthenticationPrincipal`.
17. **Usuário existente:** o `User` do `UserTicket.start` vem de um método do `UserService` (por exemplo `requireUser(Long id)`), que devolve a entidade e, se o usuário não existe mais (token emitido antes de a conta ser excluída, Fase 9), responde 401 `INVALID_TOKEN`. Isso vem **antes** da gravação: assim, qualquer `DataIntegrityViolationException` que ainda aparecer no `start` vem da unicidade (decisão 7) e nunca de uma chave estrangeira. Confira também por qual constraint o erro veio, se for fácil, antes de traduzir para 409.
18. **Dependências (ArchUnit):** `progress` pode usar `user`, `ticket` e `github` (services; entidades só por `@ManyToOne` e, aqui, a consulta de disponíveis lê `Ticket` pelo `UserTicketRepository`, como o `docs/05` seção 3 prevê). Ninguém depende de `progress` ainda (o `profile` virá na Fase 8). O módulo `github` continua sem conhecer o domínio.

## Itens

Itens marcados **[SENSÍVEL]** pedem o plano único antes de editar (concorrência, transação, autorização). Os demais seguem direto.

### 7.01 Migração V4
`src/main/resources/db/migration/V4__create_user_ticket.sql`: tabela `user_ticket` com `id` (identity), `user_id` (FK `app_user(id)` **ON DELETE CASCADE**), `ticket_id` (FK `ticket(id)`, **sem** cascade: chamado não é excluído, RN-11), `status` varchar, `started_at` timestamptz NOT NULL, `completed_at`, `solution_url`, `ci_status`, `ci_checked_at` (todos anuláveis), `version` bigint NOT NULL DEFAULT 0. **UNIQUE (`user_id`, `ticket_id`)** (RN-13). Índice em `(user_id, status)`.
CHECKs que espelham o `docs/04` seção 5: `status IN ('IN_PROGRESS','COMPLETED')`; `ci_status IS NULL OR ci_status IN ('PASSING','FAILING','UNAVAILABLE')`; se `IN_PROGRESS`, então `completed_at`, `solution_url`, `ci_status` e `ci_checked_at` são todos nulos; se `COMPLETED`, todos preenchidos e `completed_at >= started_at`.
Valide em um Postgres real (o Testcontainers do `verify` já aplica o Flyway). Reveja o estilo das V1 a V3.
Commit: `feat(progress): add user_ticket migration`

### 7.02 Enums e entidade
`progress.enums.TicketStatus` (`IN_PROGRESS`, `COMPLETED`), `progress.enums.CiStatus` (`PASSING`, `FAILING`, `UNAVAILABLE`) e `progress.entity.UserTicket` (`@Version Long version`, `@ManyToOne(fetch = LAZY, optional = false)` para `User` e `Ticket`, `@Enumerated(STRING)`, construtor `protected` vazio, sem setters). Criação por método estático `start(User, Ticket, Instant now)`; métodos `complete(String solutionUrl, CiStatus ci, Instant now)`, `updateSolution(String solutionUrl, CiStatus ci, Instant now)` (`completedAt = now`, `ciCheckedAt = now`, `startedAt` nunca muda, RN-25) e `updateCi(CiStatus ci, Instant now)`. Cada um valida estado e invariantes e lança `IllegalStateException` com mensagem clara. `completedAt >= startedAt` também é protegido (`now` anterior a `startedAt` é recusado). `spring.jpa.hibernate.ddl-auto=validate` precisa passar.
Commit: `feat(progress): add user ticket entity with state transitions`

### 7.03 Testes unitários da entidade
Transições válidas e inválidas (completar duas vezes, completar sem iniciar via estado, editar link em andamento, atualizar CI em andamento), invariantes (`startedAt` imutável, `completedAt` e `ciCheckedAt` atualizados na edição), `now` anterior a `startedAt` recusado, argumentos nulos ou em branco recusados.
Commit: `test(progress): cover user ticket state rules`

### 7.04 Repository
`UserTicketRepository`: `findByUserIdAndTicketId`; listagens do usuário por status e sem filtro (com `join fetch` do chamado e das tags, ordenação da decisão 14); consulta de **disponíveis** com `NOT EXISTS` em duas variantes (com e sem tipo), paginada, com `countQuery` explícita; `existsByUserIdAndTicketId`.
Commit: `feat(progress): add user ticket queries`

### 7.05 `ProgressService.start`
Chamado inexistente ou inativo: 404 `TICKET_NOT_FOUND` (RN-14). Já existe registro: 409 `TICKET_ALREADY_STARTED`, **inclusive** quando a violação de unicidade vem do banco (decisão 7). Crie o `UserTicketWriter` (transação curta de escrita, no padrão do `UserWriter`). Para obter o chamado use o `TicketService` (um módulo usa o service do outro): se faltar um método que devolva a entidade ou o necessário, adicione o mínimo ao `TicketService` sem quebrar os testes existentes. Devolve `UserTicketResponse`. Crie os DTOs necessários (`UserTicketResponse`).
Commit: `feat(progress): add start ticket`

### 7.06 Listagens
`ProgressService.listAvailable(userId, difficulty, type, page, size)` (RN-09, RN-10) e `listMine(userId, status)` (RN-33). Para montar `TicketSummaryResponse` sem duplicar código, crie `TicketSummaryResponse.from(Ticket)` em `ticket.dto` e faça o `TicketService` usá-lo (refatoração sem mudar comportamento; os testes existentes continuam verdes).
Commit: `feat(progress): add available and mine listings`

### 7.07 Mapeamento do GitHub para o domínio
`CiStatusMapper` (`Optional<GitHubWorkflowRun>` para `CiStatus`: `success` = `PASSING`; `failure`, `timed_out`, `startup_failure` = `FAILING`; qualquer outro valor, `conclusion` nula ou vazio = `UNAVAILABLE`) e um tradutor das exceções do módulo `github` para `BusinessException` (`INVALID_REPOSITORY_URL` 422, `REPOSITORY_NOT_FOUND_OR_PRIVATE` 422, `GITHUB_UNAVAILABLE` 503). Testes unitários de ambos fazem parte do item (tabela completa de conclusões).
Commit: `feat(progress): map github results to domain`

### 7.08 `SolutionValidator`
Recebe a URL informada e o `templateRepositoryUrl` do chamado e devolve um record com o link normalizado, o `GitHubRepositoryRef` e o `defaultBranch`. Faz a ordem 2 e 3 da decisão 12 (RN-20, RN-21, RN-22), com a comparação da decisão 11 e o tradutor do 7.07. Testes unitários com o `GitHubService` simulado: link inválido, `http://`, outro domínio, `/tree/main`, `/pull/3`, repositório privado, 404, template diferente, template nulo, template igual em outra caixa de letras, GitHub fora. Em todos os casos de link inválido, o `GitHubService` **nunca** é chamado.
Commit: `feat(progress): validate solution repository`

### 7.09 [SENSÍVEL] `ProgressService.complete`
Fluxo do `docs/05` seção 27, com as decisões 4, 6, 9, 12 e 13. Leitura do contexto em transação de leitura (devolve tipos simples) → validações e GitHub **sem transação** → transação curta no `UserTicketWriter`: recarrega, confere o estado de novo, chama `UserTicket.complete(...)`. `ObjectOptimisticLockingFailureException` (ou equivalente do `@Version`) é traduzida **fora** da transação para 409 `TICKET_NOT_IN_PROGRESS`. Falha ao ler o CI nunca bloqueia (RN-28).
Commit: `feat(progress): add complete ticket`

### 7.10 [SENSÍVEL] `ProgressService.updateSolution`
RN-25: parte de `COMPLETED` (senão 409 `TICKET_NOT_COMPLETED`), mesmas validações e mesma regra de transação do 7.09, substitui o link, `completedAt = agora`, reconsulta o CI. Conflito de versão: 409 `TICKET_CONCURRENT_UPDATE`.
Commit: `feat(progress): add solution update`

### 7.11 [SENSÍVEL] `ProgressService.refreshCi`
RN-29 e RN-41, decisão 10. Ordem: registro existe (404) → `COMPLETED` (409 `TICKET_NOT_COMPLETED`) → intervalo de 1 minuto (429 `CI_REFRESH_TOO_SOON`) → GitHub fora da transação → transação curta que grava. Conflito de versão: 409 `TICKET_CONCURRENT_UPDATE`.
Commit: `feat(progress): add ci refresh with cooldown`

### 7.12 [SENSÍVEL] `ProgressController` e DTOs
Rotas da seção 7.2 do `docs/05` sob `/api/me/tickets`: `GET /available`, `GET ""` (com `status` opcional), `POST /{ticketId}/start` (201), `POST /{ticketId}/complete` (200), `PUT /{ticketId}/solution` (200), `POST /{ticketId}/ci/refresh` (200). Mapeie `/available` de modo que nunca seja confundido com `/{ticketId}`. DTOs: `UserTicketResponse` (ticketId, title, shortDescription, type, difficulty, tags, status, startedAt, completedAt, solutionUrl, ciStatus, ciCheckedAt) e `SolutionRequest` (`@NotBlank solutionUrl`; corpo malformado = 400). O usuário vem só do `@AuthenticationPrincipal` (decisão 16). Controller só fala com o service e só usa DTOs.
Commit: `feat(progress): add progress endpoints`

### 7.13 Testes unitários do service
Mockito, `GitHubService` simulado e `Clock` fixo, cobrindo todos os caminhos de erro do `docs/05` seção 27 e das decisões 3 a 12: `start` (404, 409, unicidade do banco), `complete` (404, 409, 422 em cada variante, 503, CI indisponível não bloqueia, dupla conclusão, conflito de versão), `updateSolution`, `refreshCi` (404, 409, 429 em 59 s, liberado em exatamente 60 s, 503 mantém o valor anterior, repositório sumido grava `UNAVAILABLE`), listagens.
Commit: `test(progress): cover service rules`

### 7.14 Testes de integração
Testcontainers e `MockMvc`, estendendo `IntegrationTestBase`; `GitHubService` substituído por `@MockitoBean` (anotação do Spring Boot 4: `org.springframework.test.context.bean.override.mockito.MockitoBean`); o token de acesso vem do `JwtService.generateAccessToken` (veja como o teste de proteção de rotas da Fase 6 faz).
- **Fluxo:** iniciar, listar em andamento, concluir (selo `PASSING`), editar o link (`completedAt` muda, `startedAt` não), atualizar o selo (200 e depois 429).
- **Constraints da migração**, por `JdbcTemplate` (insert que deve falhar): em andamento com `completed_at` preenchido; concluído sem `solution_url`; `completed_at < started_at`; par duplicado; `ci_status` inválido. Excluir o usuário apaga os registros (CASCADE); excluir um chamado com registro falha (sem cascade).
- **Concorrência real** (várias threads, `CyclicBarrier`): dois `start` simultâneos (um 201 e um 409, um único registro no banco); duas conclusões simultâneas (um 200 e um 409, `version` incrementada, um único COMPLETED). Para garantir que as duas conclusões passem pela checagem de estado antes de qualquer gravação, faça o mock do `GitHubService` esperar com um `CountDownLatch`.
- **RN-06:** o usuário B não enxerga nem altera o registro do usuário A; `available` do A não lista o que ele já iniciou.
- **Segurança:** sem token = 401 em todas as rotas; link com `/pull/3`, `http://` ou outro domínio = 422 e o `GitHubService` nunca é chamado.
- O que precisa sobreviver à transação é conferido por outra conexão (`JdbcTemplate`).
Commit: `test(progress): cover full flow and concurrency`

### 7.15 [MANUAL, do Breno] Teste ponta a ponta com o chamado 001 real
O Claude Code **não executa** este item (precisa de conta do GitHub, `GITHUB_API_TOKEN` no `.env` e repositórios reais). Ele deve apenas **escrever o roteiro** em `.claude/relatorios/fase-07/7.15-roteiro.md`: pré-requisitos (chamado 1 com o `templateRepositoryUrl` real no seed de dev, token de acesso pelo login ou pela página de dev, token da API do GitHub só leitura de repositórios públicos), os passos para criar duas cópias do template (uma com o CI verde e outra com o CI falhando) e os resultados esperados (`PASSING`, `FAILING`, e `UNAVAILABLE` quando se conclui logo depois do push, depois `ci/refresh` corrigindo). Sem commit.

### 7.16 Arquivo `.http`
`http/progress.http` com todas as chamadas das rotas (sucesso e os erros principais: 404, 409, 422, 429), no estilo do `http/tickets.http`. Tokens nas variáveis do `http-client.private.env.json` (fora do Git), nunca valores reais no arquivo.
Commit: `docs: add http requests for progress endpoints`

## Fim da fase
Rode `/fechar-fase 7`. Atualizações de documentação que a fase exige (faça em um commit `docs:` separado, mostrando o diff ao Breno):
- `docs/05-arquitetura.md`: nova "Parte 5: Progress" com as decisões acima (numere a partir de A-37), o código `TICKET_CONCURRENT_UPDATE` na tabela da seção 9, a correção da seção 28 (o refresh faz **duas** chamadas ao GitHub, porque precisa do `default_branch`) e o estado do `ProgressService` no diagrama da seção 3.
- `docs/04-modelo-de-dominio.md`: nada a mudar, a não ser que a implementação tenha divergido (diga ao Breno se divergiu).
- Atualize a seção "Convenções" do `CLAUDE.md` se a fase tiver criado um padrão novo (o `UserTicketWriter` para transações curtas).
