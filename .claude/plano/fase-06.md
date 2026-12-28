# Fase 6: Autenticação (branch `feat/authentication`)

Objetivo: login com GitHub, access token JWT, refresh token rotativo e rotas protegidas respondendo 401 em JSON (A-15 a A-25; doc 05, seções 14 a 22).

## Estado
Itens 6.01 a 6.06 já commitados. O item 6.07 foi escrito, mas **ainda não está no projeto** (o Breno não aplicou). Confira com `git log`.

## Decisões já tomadas
- Access token JWT HS256, 15 min. Claims: `sub` (id interno), `username`, `iss`, `iat`, `exp`.
- Refresh token opaco de 256 bits, 14 dias, rotativo. No banco só o hash SHA-256. Cookie `refresh_token`: HttpOnly, Secure conforme o perfil, SameSite=Lax, Path=/api/auth.
- Reuso de refresh token já revogado revoga TODOS os tokens do usuário (A-21).
- `RefreshTokenService.rotate` devolve `Optional<Rotation>` (lançar exceção desfaria o `revokeAllByUserId`). `revokeIfActive` é um UPDATE condicional atômico: retorno 0 = perdeu a corrida = tratar como reuso.
- Erros 401 em JSON: `INVALID_REFRESH_TOKEN`, `INVALID_TOKEN`, `TOKEN_EXPIRED`. CSRF desligado em `/api/**`. Sessão do Spring só durante o login OAuth2, invalidada no fim.
- Módulo `authentication` depende só de `user`. A tabela do usuário é `app_user`.
- `JWT_SECRET` sem valor padrão (falha ao subir, de propósito). Segredos nunca no chat, no Git nem em log.

## Itens

### 6.07 Testes do refresh token  
Testes unitários (`RefreshTokenServiceTest`, Mockito) e de integração (`RefreshTokenIntegrationTest`, Testcontainers) do `RefreshTokenService`, mais o utilitário `TokenHashes` (SHA-256 calculado pelo próprio teste). Cobrir: emitir guarda só o hash e expira em 14 dias; token de 43 caracteres; rotação válida; token desconhecido, em branco ou nulo (sem tocar no banco); reuso revoga todos e persiste (conferir por `JdbcTemplate`); reuso não afeta outro usuário; perdeu a corrida vira reuso; expirado e no instante exato do vencimento; concorrência com 6 threads e `CyclicBarrier` (exatamente 1 vencedor, 0 tokens ativos no fim); `revoke` idempotente; excluir o usuário apaga os tokens (CASCADE).
Pacote dos testes: `src/test/java/io/github/obrenoxs/chamaodev/authentication/service/`.
Commit: `test(authentication): cover refresh token rotation and reuse`

### 6.08 [SENSÍVEL] AuthController: refresh e logout
`POST /api/auth/refresh`: lê o cookie, chama `rotate`, devolve `accessToken` e `expiresIn` no corpo e grava o novo cookie. `Optional.empty()` vira 401 `INVALID_REFRESH_TOKEN` (via `BusinessException`) e o cookie é apagado. `POST /api/auth/logout`: revoga o token, apaga o cookie, 204 (idempotente). A flag `Secure` do cookie vem de uma propriedade por perfil (ex.: `app.security.cookie-secure`: false em dev, true em produção). Antes de implementar, leia `BusinessException`, `GlobalExceptionHandler` e o `application.yml`.
Commit: `feat(authentication): add refresh and logout endpoints`

### 6.09 [SENSÍVEL] Login com GitHub
`GitHubOAuth2UserService` (busca o usuário no GitHub e chama `UserService.upsert(githubId, username, name, avatarUrl)`) e `OAuth2LoginSuccessHandler` (emite o refresh token, grava o cookie, invalida a sessão temporária e redireciona para `app.frontend.redirect-url`). O token do GitHub nunca vai para log nem para o front-end. Propriedades `GITHUB_CLIENT_ID` e `GITHUB_CLIENT_SECRET` vêm do ambiente; no `.env.example` só os nomes.
Commit: `feat(authentication): handle github login and issue refresh cookie`

### 6.10 [SENSÍVEL] SecurityConfig
Em `shared.config`: `oauth2Login` com escopo `read:user`; resource server JWT usando o decoder do `JwtService` (exposto como bean); conversor `sub` para `AuthenticatedUser`; rotas públicas e protegidas conforme doc 05, seção 18; `/api/**` sem sessão e com CSRF desligado; 401 em JSON (`INVALID_TOKEN` ou `TOKEN_EXPIRED`, distinguidos pela mensagem da exceção do decoder), sem redirecionar para tela de login.
Commit: `feat(shared): configure security with oauth2 login and jwt`

### 6.11 GET /api/me
`UserController` com `GET /api/me` devolvendo `MeResponse`. O teste provisório que espera 403 passa a esperar 401.
Commit: `feat(user): add current user endpoint`

### 6.12 Testes de proteção das rotas
Testes MockMvc: sem token = 401 `INVALID_TOKEN`; token expirado = 401 `TOKEN_EXPIRED`; token adulterado, de outro emissor e `alg=none` = 401; token válido = 200; rotas públicas abertas; `refresh` e `logout` sem cookie = 401 / 204; ciclo completo refresh, reuso, revogação geral.
Commit: `test(authentication): cover route protection`

### 6.13 Teste manual do login real
O Breno faz o login no navegador com o GitHub. Decisão dele: criar ou não uma página de desenvolvimento (só no perfil `dev`) para obter o access token. Se sim: `chore(authentication): add dev page to obtain access token`. Arquivos de token do HTTP Client vão em `http-client.private.env.json`, fora do Git.

### 6.14 Limpeza de tokens expirados
`@Scheduled` diário que apaga refresh tokens expirados (habilitar o agendamento, query de delete no repository, teste).
Commit: `feat(authentication): purge expired refresh tokens`

### 6.15 ArchUnit
Regra: `authentication` depende só de `user` (e de `shared`).
Commit: `test: restrict authentication dependencies`

## Fim da fase
Rodar `/fechar-fase 6`. Ajustar no doc 05: a FK aponta para `app_user` (não `user`) e registrar as decisões e propriedades novas da autenticação.
