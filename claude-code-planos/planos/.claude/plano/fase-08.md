# Fase 8: profile (branch `feat/profile`)

Objetivo: perfil público por `username`, só leitura, montado a partir de `user` e `progress` (RN-30 a RN-34; `docs/03` seção 6; `docs/04` seção 6; `docs/05` seções 3, 7.1 e 9).

## Estado inicial
- Fases 0 a 7 concluídas e mescladas. Crie a branch: `git switch main && git pull && git switch -c feat/profile`.
- `profile` não tem tabela própria: só junta dados de outros módulos. Existem apenas os `package-info.java` de `profile.{controller,dto,service}`.
- `GET /api/profiles/**` já é público no `SecurityConfig`.
- `User` (`user.entity`) tem `username` **sem** restrição de unicidade; `UserService.findById` lança `USER_NOT_FOUND` (404, "Este perfil não existe"). O `UserRepository` só tem `findByGithubId`.
- `progress` (Fase 7): `UserTicket`, `UserTicketRepository`, `ProgressService`, enums `TicketStatus` e `CiStatus`.

## Decisões já tomadas (não reabra; implemente assim)
1. **Dependências:** `profile` usa só o **service** de `user` e o **service** de `progress` (nunca repository). `progress` e `user` não conhecem `profile`.
2. **Troca de nome no GitHub (RN-02):** o `username` só é atualizado quando a pessoa faz login. Se A trocou de nome mas não logou de novo, e B passa a usar o nome antigo de A, duas linhas ficam com o mesmo `username`. Regra: **vale o login mais recente**. Para isso, a migração `V5__add_user_last_login.sql` adiciona `app_user.last_login_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP` e um índice `idx_app_user_username_lower` em `lower(username)`. `User.updateProfile` passa a atualizar `lastLoginAt` (a cada login). Não crie unicidade em `username` (quebraria o login de B).
3. **Busca sem diferenciar maiúsculas:** `UserRepository.findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc`. Nome fora do padrão do GitHub (`[A-Za-z0-9-]{1,39}`) = 404 sem consultar o banco.
4. **DTO entre módulos:** `UserService.findByUsername(String)` devolve `UserSummaryResponse(id, username, name, avatarUrl)` em `user.dto`. É usado só entre módulos e **nunca** devolvido por um controller.
5. **O que sai no perfil público** (`ProfileResponse`): `username`, `name`, `avatarUrl`, `stats` e `history`. **Nunca** `id` interno nem `githubId` (teste com `jsonPath(...).doesNotExist()`). Chamados `IN_PROGRESS` **nunca** aparecem (RN-33).
6. **Estatísticas** (`ProfileStatsResponse`): `totalCompleted`, `byDifficulty` e `byType` (mapas com **todas** as chaves, com zero quando não há), `tags` (união dos chamados concluídos, ordenadas alfabeticamente, sem repetição). Tudo calculado na hora (M-03), nada gravado.
7. **Histórico** (`CompletedTicketResponse`): `ticketId`, `title`, `difficulty`, `type`, `tags`, `startedAt`, `completedAt`, `durationSeconds` (= `completedAt - startedAt`, RN-32), `solutionUrl`, `ciStatus`. Ordem: `completedAt` decrescente. **Chamados desativados continuam no histórico** (RN-11). Sem paginação no MVP.
8. **Quem calcula:** `progress` expõe `ProgressService.getCompletedSummary(Long userId)` (devolve `CompletedSummaryResponse` em `progress.dto`, com os totais e o histórico acima); `profile` só monta o `ProfileResponse`. As agregações vêm de consultas no `UserTicketRepository` (sem carregar tudo em memória só para contar, e sem N+1 nas tags: `join fetch` ou `default_batch_fetch_size`, que já está configurado).
9. Usuário sem conclusões: 200 com zeros e listas vazias (não é 404).

## Itens

### 8.01 Resumo dos concluídos em `progress`
`UserTicketRepository`: consulta dos concluídos do usuário (com chamado e tags), contagem agrupada por nível e por tipo. `ProgressService.getCompletedSummary(userId)` e os DTOs `CompletedSummaryResponse` e `CompletedTicketResponse`. Testes unitários do cálculo (zeros nas chaves ausentes, tags sem repetição e ordenadas, duração, ordem do histórico) e de integração do repository (só `COMPLETED` entra; `IN_PROGRESS` fica de fora; chamado desativado entra).
Commit: `feat(progress): add completed tickets summary for profiles`

### 8.02 Busca por username no `user`
Migração `V5__add_user_last_login.sql`, campo `lastLoginAt` e `User.updateProfile` atualizado (confira os testes existentes do `UserWriter` e do `UserService`), `UserRepository.findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc`, `UserService.findByUsername` e `UserSummaryResponse`. Não encontrado: 404 `USER_NOT_FOUND`. Testes: caixa diferente, nome inexistente, nome fora do padrão, **dois usuários com o mesmo username: vence o de login mais recente**.
Commit: `feat(user): add lookup by username`

### 8.03 DTOs do perfil
`ProfileResponse`, `ProfileStatsResponse` e (reaproveitando ou mapeando) `CompletedTicketResponse` em `profile.dto`. Decida entre reaproveitar o DTO de `progress` ou mapear para um próprio: a regra do projeto é que o formato público do perfil não mude só porque o DTO interno mudou, então **mapeie** para um DTO do `profile` se os campos divergirem; se forem idênticos, reaproveitar é aceitável e deve ser dito no relatório. Records, sem lógica.
Commit: `feat(profile): add profile dtos`

### 8.04 `ProfileService` e `ProfileController`
`GET /api/profiles/{username}` (público): `UserService.findByUsername` → `ProgressService.getCompletedSummary(user.id())` → `ProfileResponse`. Controller só fala com o service. 404 `USER_NOT_FOUND` para perfil inexistente.
Commit: `feat(profile): add public profile endpoint`

### 8.05 Testes
- **Unitários** (`ProfileService` com os services simulados): monta o perfil; usuário inexistente propaga o 404.
- **Integração** (Testcontainers, `MockMvc`, sem token): perfil sem conclusões (zeros e listas vazias); com várias conclusões (totais por nível e tipo, tags, histórico na ordem certa e com a duração); chamado em andamento **não** aparece; chamado desativado continua no histórico; username com caixa diferente; username inexistente = 404; o JSON **não** contém `id` nem `githubId`; perfil de outro usuário não vaza dados; troca de username (dois usuários com o mesmo nome antigo: vence o login mais recente).
- O que precisa sobreviver à transação é conferido por outra conexão (`JdbcTemplate`).
Commit: `test(profile): cover public profile`

### 8.06 ArchUnit
No `ArchitectureTest`: `profile` depende só de `user` e `progress` (e `shared`); `progress` depende só de `user`, `ticket` e `github`; nenhum outro módulo depende de `profile`. Não enfraqueça nenhuma regra existente.
Commit: `test: restrict profile dependencies`

## Fim da fase
`/fechar-fase 8`. Documentação (commit `docs:` separado, mostrando o diff ao Breno): `docs/05-arquitetura.md` ganha a "Parte 6: Perfil" com as decisões acima (numere a partir da próxima decisão livre, `A-NN`), o campo `last_login_at` e o motivo; confira a tabela da seção 3 e o diagrama de dependências.
