# Fase 9: conta e administração (branch `feat/account-and-admin`)

Objetivo: exclusão de conta (RN-40, LGPD) e publicação de chamados por mantenedores (RN-35 a RN-38). Documentos: `docs/03` (seções 7 e 8), `docs/05` (seções 7.2, 7.4, 9, 11, 14 a 22).

## Estado inicial
- Fases 0 a 8 concluídas e mescladas. Crie a branch: `git switch main && git pull && git switch -c feat/account-and-admin`.
- `SecurityConfig` hoje bloqueia **tudo** em `/api/admin/**` com `denyAll()`. O `JsonSecurityErrorHandler` já responde 403 com o código `FORBIDDEN`. O access token (JWT) tem `sub` (id interno), `username`, `iss`, `iat`, `exp`, e é gerado em `AuthController.refresh` por `JwtService.generateAccessToken(userId, username)`. `AuthenticatedUserJwtConverter` cria o principal sem autoridades.
- `user` e `ticket` **não podem** depender de outros módulos (ArchUnit). `authentication` só depende de `user`.
- `Ticket` tem setters públicos (código da Fase 3); o `id` vem do `chamado.yml` (M-01). `TicketRepository` só tem `findByIdAndActiveTrue`, as listagens ativas e `JpaRepository`.

## Decisões propostas (o Breno confirma antes de começar: item 9.01 e 9.04; implemente assim)
**Exclusão de conta (RN-40):**
1. `DELETE /api/me` com corpo `{ "confirmUsername": "<username>" }`. Se não bater com o username **atual do banco** (sem diferenciar maiúsculas; não use o claim do token, que pode estar velho): 422 `ACCOUNT_DELETION_NOT_CONFIRMED`. Corpo ausente ou em branco: 400.
2. A exclusão é **imediata e definitiva**, sem prazo de espera. Apaga o `User`; o banco apaga `user_ticket` e `refresh_token` por `ON DELETE CASCADE` (A-14, os módulos não se chamam). Resposta 204.
3. **Cookie:** o módulo `user` não pode depender de `authentication`, então o `DELETE /api/me` **não** limpa o cookie. O front-end chama `POST /api/auth/logout` em seguida (público e idempotente, já limpa o cookie), e se não chamar, a próxima tentativa de `refresh` falha com 401 e limpa o cookie. Isso muda o texto da Notion ("Limpa o cookie") e deve ser registrado no `docs/05`.
4. O access token emitido antes da exclusão continua válido por até 15 minutos, mas sem efeito: `GET /api/me` devolve 404 `USER_NOT_FOUND`; em `progress`, o usuário é carregado por `UserService` e, se não existir, a resposta é 401 `INVALID_TOKEN` (confira o `start` da Fase 7). Teste isso.
5. Backups: a plataforma só guarda dados públicos do GitHub (RN-04). A política de retenção de backups do banco fica para a Fase 10 (hospedagem) e deve constar no `docs/03`.

**Cadastro de chamados (RN-38) e mantenedores (RN-37):**
6. **Endpoint de administração** (não leitura automática do `chamado.yml` no MVP): `POST /api/admin/tickets` e `PATCH /api/admin/tickets/{id}/active`.
7. **Mantenedor = lista de `githubId` na configuração:** `app.admin.github-ids` (`${ADMIN_GITHUB_IDS:}`, lista separada por vírgulas, vazia por padrão = ninguém é mantenedor), em `authentication.config` (`AppAdminProperties`, `@Validated`).
8. **Como a autoridade chega à rota:** o access token ganha o claim `roles` (lista, `["MAINTAINER"]` ou vazia). Quem emite (`AuthController.refresh`) descobre o `githubId` pelo `UserService` e compara com `AppAdminProperties`. `AuthenticatedUserJwtConverter` transforma `roles` em autoridades `ROLE_<ROLE>`. `SecurityConfig`: `/api/admin/**` exige `hasRole("MAINTAINER")` (sem token = 401; usuário comum = 403 `FORBIDDEN`). Consequência aceita e registrada: retirar alguém da lista só vale depois de até 15 minutos (expiração do access token).
9. **Validação no cadastro:** `templateRepositoryUrl` por `@Pattern` (`^https://github\.com/[A-Za-z0-9-]{1,39}/[A-Za-z0-9._-]{1,100}$`, porque `ticket` não pode usar o módulo `github`); `id` informado (>0); título e descrição curta obrigatórios; `type` e `difficulty` válidos; tags em minúsculas `[a-z0-9-]+` (as que não existem são criadas). `id` repetido: 409 `TICKET_ALREADY_EXISTS`. O cadastro **não** consulta o GitHub (o mantenedor segue o checklist do `docs/02`); verificar `isTemplate` é uma melhoria futura.
10. `PATCH .../active` com `{ "active": true|false }`: `id` inexistente = 404 `TICKET_NOT_FOUND` (busque com `findById`, que enxerga também os inativos). Desativar não apaga nada (RN-11). Use métodos com nome de regra na entidade (`activate()`, `deactivate()`), sem espalhar `setActive`.

## Itens

### 9.01 Registrar a decisão da exclusão de conta
Atualize `docs/03` (RN-40: fluxo definido pelas decisões 1 a 5 e linha no histórico) e deixe o `docs/05` seção 13 sem a pendência da confirmação. **Antes de commitar, mostre o texto ao Breno** para confirmar as decisões 1 a 5.
Commit: `docs: define account deletion flow`

### 9.02 [SENSÍVEL] Exclusão de conta
`UserService.delete(userId, confirmUsername)` (transação, confirmação, `deleteById`) e `DELETE /api/me` (204) com `DeleteAccountRequest`. Garanta o que a decisão 4 pede, incluindo o caso do `start` de um usuário já excluído.
Commit: `feat(user): add account deletion`

### 9.03 Testes da exclusão
Integração (Testcontainers + `MockMvc`): após excluir, **não sobram** linhas em `user_ticket` nem `refresh_token` do usuário, as do outro usuário continuam intactas e os chamados do catálogo não mudam; confirmação errada = 422 e nada é apagado; corpo ausente = 400; sem token = 401; o perfil público do usuário passa a 404; `GET /api/me` com o token antigo = 404; `start` com o token antigo = 401; um `refresh` depois da exclusão = 401 `INVALID_REFRESH_TOKEN`. Confira o banco por `JdbcTemplate`.
Commit: `test(user): cover account deletion cascade`

### 9.04 Registrar a decisão dos chamados e dos mantenedores
Atualize `docs/03` (RN-38 vira **Definida** com as decisões 6, 9 e 10; RN-37 detalhada com a 7 e a 8; histórico) e `docs/05` (seção 7.4 com as rotas e os corpos; seção 9 com `TICKET_ALREADY_EXISTS` e `FORBIDDEN`; seção 18 com `/api/admin/**` exigindo mantenedor; seção 22 sem a pendência; nova decisão para o claim `roles` e os 15 minutos). **Mostre o texto ao Breno antes de commitar.**
Commit: `docs: close ticket registration and maintainer decisions`

### 9.05 [SENSÍVEL] Endpoints de administração
`AppAdminProperties`; claim `roles` em `JwtService` (aceite `roles` na geração; mantenha compatibilidade com os testes existentes) e em `AuthController.refresh`; conversão para autoridades; `SecurityConfig` com `hasRole("MAINTAINER")`; `POST /api/admin/tickets` e `PATCH /api/admin/tickets/{id}/active` com DTOs `CreateTicketRequest`, `ChangeTicketActiveRequest` e `AdminTicketResponse`; `ADMIN_GITHUB_IDS` no `.env.example` (só o nome); IDs falsos óbvios no `application-test.yml`. Controller em `ticket.controller` (ou `ticket.controller` com `AdminTicketController`), sem acessar repository.
Commit: `feat(ticket): add admin endpoints`

### 9.06 Testes de administração
Integração: sem token = 401; usuário comum = 403 `FORBIDDEN` (JSON); mantenedor cria (201) e recebe `id` repetido 409, URL de template inválida 400, tag inválida 400; o chamado criado aparece no catálogo; `PATCH active=false` faz o chamado **sumir** do catálogo (`GET /api/tickets`, `GET /api/tickets/{id}` = 404) e de `available`, **continuar** no histórico de quem o concluiu (`/api/me/tickets` e perfil público), não poder mais ser iniciado (404) e poder ser concluído por quem já o iniciou; `active=true` o traz de volta; `id` inexistente = 404. Testes unitários do `JwtService` (claim `roles`) e do conversor.
Commit: `test(ticket): cover admin access and deactivation`

## Fim da fase
`/fechar-fase 9`. Atualize o `docs/05` (nova parte da fase com decisões numeradas) e o `.env.example`. Lembre o Breno de que, para testar o `/api/admin/**` à mão, ele precisa pôr o **seu** `githubId` em `ADMIN_GITHUB_IDS` no `.env` (o Claude Code não lê o `.env`).
