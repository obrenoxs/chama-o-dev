# Chama o Dev: Arquitetura

> Documento 05, construído em partes.
> **Parte 1** (seções 1 a 6): estilo e organização do código. **Parte 2** (seções 7 a 13): endpoints da API. **Parte 3** (seções 14 a 22): login com GitHub, JWT e refresh token. **Parte 4** (seções 23 a 31): integração com a API do GitHub.
> Os nomes de classes e pacotes seguem o glossário do documento 04, seção 2 (código em inglês).

## 1. Estilo da aplicação

**Monólito modular:** uma única aplicação Spring Boot, dividida internamente em módulos com responsabilidades bem separadas. Não há microserviços no MVP.

Motivos:
- O MVP é pequeno. Uma aplicação só é mais simples de desenvolver, testar e publicar.
- Os módulos já nascem separados, então uma divisão futura em serviços não exige reescrever o código.

Resumo técnico:

| Item | Escolha |
|---|---|
| Linguagem | Java 25 |
| Framework | Spring Boot (versão compatível com Java 25) |
| API | REST |
| Front-end | Web, no MVP (stack e telas definidas depois da arquitetura) |
| Persistência | Spring Data JPA |
| Banco da plataforma | **PostgreSQL** |
| Login | Spring Security OAuth2 Client (GitHub) |
| Build | Maven |

O H2 em memória vale **apenas** para os repositórios dos chamados (D-11). A plataforma usa PostgreSQL.

## 2. Organização dos pacotes: módulo + camadas

Cada módulo representa uma área do domínio e contém as suas próprias camadas.

```
dev.chamaodev
├── ChamaODevApplication
│
├── shared
│   ├── config           (segurança, CORS, beans gerais)
│   └── exception        (exceções base e handler global)
│
├── user
│   ├── controller       UserController
│   ├── service          UserService
│   ├── repository       UserRepository
│   ├── entity           User
│   └── dto
│
├── ticket
│   ├── controller       TicketController
│   ├── service          TicketService
│   ├── repository       TicketRepository, TagRepository
│   ├── entity           Ticket, Tag, TicketType, Difficulty
│   └── dto
│
├── progress             (a relação usuário-chamado)
│   ├── controller       ProgressController
│   ├── service          ProgressService
│   ├── repository       UserTicketRepository
│   ├── entity           UserTicket, TicketStatus, CiStatus
│   └── dto
│
├── profile
│   ├── controller       ProfileController
│   ├── service          ProfileService
│   └── dto
│
├── authentication
│   ├── controller       AuthController
│   ├── service          GitHubOAuth2UserService, OAuth2LoginSuccessHandler,
│   │                    JwtService, RefreshTokenService
│   ├── repository       RefreshTokenRepository
│   └── entity           RefreshToken
│
└── github               (integração externa)
    ├── client           GitHubClient (chamadas à API do GitHub)
    ├── config           GitHubApiProperties, GitHubClientConfig
    ├── service          GitHubService
    ├── dto              GitHubRepositoryRef, GitHubRepositoryInfo, GitHubWorkflowRun
    └── exception        InvalidRepositoryUrlException, RepositoryNotFoundException,
                         GitHubUnavailableException
```

### O que cada módulo faz

| Módulo | Responsabilidade | Regras de referência |
|---|---|---|
| `user` | Dados do usuário autenticado | RN-01 a RN-04, RN-06 |
| `ticket` | Catálogo: listagem, detalhe, ativação e desativação | RN-07 a RN-11, RN-35 a RN-38 |
| `progress` | Iniciar, concluir e editar link; guarda o estado de cada usuário | RN-12 a RN-25, RN-29 |
| `profile` | Estatísticas e histórico públicos. **Só leitura**, sem entidade própria | RN-30 a RN-34 |
| `authentication` | Login com GitHub, emissão e renovação de tokens, logout | RN-01 a RN-03 |
| `github` | Isolado: tudo que fala com a API do GitHub passa por aqui | RN-20 a RN-22, RN-26 a RN-28 |
| `shared` | Configuração e tratamento de erros comuns a todos | RN-24 |

## 3. Regras de dependência entre módulos

```
profile ──┬──▶ progress ───┬──▶ user
          │                ├──▶ ticket
          └──▶ user        └──▶ github

authentication ──▶ user
```

`user`, `ticket` e `github` **não dependem de nenhum outro módulo**. O `profile` usa só `user` e `progress`; ninguém depende do `profile`. O `ArchitectureTest` confere tudo isso. As regras:

1. **Sem ciclos.** Se o módulo A depende de B, B nunca pode depender de A.
2. **Dentro do módulo:** `controller → service → repository`. O controller nunca acessa o repository direto.
3. **Entre módulos:** um módulo usa o **service** de outro, nunca o repository. A exceção são as referências entre entidades (`UserTicket` aponta para `User` e `Ticket` com `@ManyToOne`).
4. **Entidades não vazam para fora da API.** Os controllers recebem e devolvem DTOs, nunca entidades.
5. **O módulo `github` não conhece o domínio.** Ele recebe uma URL e devolve fatos ("existe", "é público", "veio do template X", "último CI passou"). Quem decide o que isso significa é o `progress`.

### Por que `profile` e `progress` ficam separados?

O `profile` só **lê** e agrega dados do `progress` (totais, histórico, tags). Separar evita que o módulo de progresso, que tem regras de escrita e de transição de estado, fique carregado de consultas de estatística.

### Onde fica a listagem "disponíveis para mim"?

A listagem de disponíveis exclui os chamados que o usuário já tem registro, então precisa conhecer `UserTicket`. Se ela ficasse em `ticket`, esse módulo passaria a depender de `progress`, que já depende de `ticket`, e isso criaria um **ciclo**.

Solução: a listagem **pública** (sem login, mostra todos os ativos) fica em `ticket`. A listagem **do usuário logado** (só disponíveis) fica em `progress`. Os endpoints são definidos na Parte 2.

## 4. Convenções de nomes

| Item | Convenção | Exemplo |
|---|---|---|
| Idioma do código | **Inglês** em classes, campos, enums, pacotes e endpoints | `UserController`, `startedAt`, `IN_PROGRESS` |
| Idioma dos documentos | Português, com glossário no documento 04 | "chamado" = `Ticket` |
| Pacote base | `dev.chamaodev` (a confirmar) | |
| Pacotes | Minúsculas, sem acento, no singular | `progress`, `exception` |
| Sufixos técnicos | Padrão do Spring | `Controller`, `Service`, `Repository`, `DTO` |
| Enums | Valores em maiúsculas | `IN_PROGRESS` |

## 5. Decisões desta parte

| # | Decisão |
|---|---|
| A-01 | Monólito modular, sem microserviços no MVP |
| A-02 | Pacotes organizados por **módulo + camadas** |
| A-03 | Módulos: `user`, `ticket`, `progress`, `profile`, `authentication`, `github`, `shared` |
| A-04 | Dependências sem ciclos; módulos conversam via service, nunca via repository |
| A-05 | `github` é um módulo isolado e não conhece o domínio |
| A-06 | Controllers trabalham com DTOs, não com entidades |
| A-07 | Todo o código em inglês, documentos em português (ver M-08 no documento 04) |
| A-08 | Banco da plataforma: **PostgreSQL** |

## 6. Em aberto

- Pacote base (`dev.chamaodev`).
- Controle de versão do esquema do banco (migrations, provavelmente Flyway).
- Como o PostgreSQL roda em desenvolvimento (provavelmente Docker Compose).

## 7. Parte 2: Endpoints da API

Todas as rotas ficam sob `/api`. Os nomes das rotas e dos campos JSON seguem o código, em inglês (A-07). Entre colchetes, o módulo e o controller responsável.

### 7.1 Rotas públicas (sem login)

| Método | Rota | O que faz | Regras |
|---|---|---|---|
| GET | `/api/tickets?difficulty=EASY&type=BUG&page=0&size=10` | Lista os chamados **ativos**, paginada. `difficulty` é obrigatório; `type` é opcional. Ordenação por `id` crescente | RN-05, RN-08, RN-10 |
| GET | `/api/tickets/{id}` | Detalhe de um chamado ativo (título, descrição, tipo, nível, tags, link do template) | RN-05, RN-07 |
| GET | `/api/profiles/{username}` | Perfil público: totais, concluídos por nível e tipo, tags praticadas e histórico de concluídos | RN-30 a RN-32 |

Responsáveis: `ticket.TicketController` e `profile.ProfileController`.

### 7.2 Rotas do usuário logado (`/api/me`)

| Método | Rota | O que faz | Regras |
|---|---|---|---|
| GET | `/api/me` | Dados do usuário logado | RN-02 |
| GET | `/api/me/tickets/available?difficulty=EASY&type=BUG&page=0&size=10` | Lista só os chamados **disponíveis** para ele (ativos e sem registro dele) | RN-09, RN-10 |
| GET | `/api/me/tickets?status=IN_PROGRESS` | Os chamados dele. `status` opcional: `IN_PROGRESS` ou `COMPLETED` | RN-33 |
| POST | `/api/me/tickets/{ticketId}/start` | Inicia o chamado. Cria o `UserTicket` em `IN_PROGRESS` | RN-14, RN-15 |
| POST | `/api/me/tickets/{ticketId}/complete` | Conclui o chamado. Corpo: `{ "solutionUrl": "..." }` | RN-16, RN-19 a RN-22, RN-26 a RN-29 |
| PUT | `/api/me/tickets/{ticketId}/solution` | Troca o link da solução de um chamado já concluído. Corpo: `{ "solutionUrl": "..." }` | RN-25 |
| POST | `/api/me/tickets/{ticketId}/ci/refresh` | Reconsulta o selo de CI de um chamado concluído (no máximo uma vez por minuto) | RN-29, RN-41 |
| DELETE | `/api/me` | Exclui a conta e todos os dados do usuário, de forma imediata e definitiva. Corpo: `{ "confirmUsername": "..." }`, que precisa bater com o username atual do banco (sem diferenciar maiúsculas). 204 | RN-40 |

Responsáveis: `user.UserController` (`/api/me`, `DELETE /api/me`) e `progress.ProgressController` (todas as rotas de `/api/me/tickets`).

Como o usuário é sempre o logado, **nenhuma rota recebe o id do usuário na URL**. Isso garante a RN-06 (cada um só mexe nos próprios chamados), porque não existe como informar o usuário de outra pessoa.

### 7.3 Rotas de login e tokens

| Método | Rota | O que faz |
|---|---|---|
| GET | `/oauth2/authorization/github` | Inicia o login: redireciona para o GitHub (gerada pelo Spring Security) |
| GET | `/login/oauth2/code/github` | Volta do GitHub com o `code` e conclui o login (gerada pelo Spring Security) |
| POST | `/api/auth/refresh` | Troca o refresh token (cookie) por um novo access token e um novo refresh token |
| POST | `/api/auth/logout` | Revoga o refresh token e limpa o cookie |

O passo a passo está na Parte 3. As rotas `/api/auth/**` são tratadas por `authentication.AuthController`.

### 7.4 Rotas administrativas (mantenedores)

Só mantenedores (RN-37). Sem token: 401. Usuário comum: 403 `FORBIDDEN`.

| Método | Rota | O que faz | Regras |
|---|---|---|---|
| POST | `/api/admin/tickets` | Cadastra um chamado ativo. Corpo: `{ "id", "title", "shortDescription", "type", "difficulty", "templateRepositoryUrl", "tags": [...] }`. 201 com o chamado criado. `id` repetido: 409 `TICKET_ALREADY_EXISTS`. Corpo inválido: 400 | RN-38 |
| PATCH | `/api/admin/tickets/{id}/active` | Ativa ou desativa. Corpo: `{ "active": true }`. 200 com o chamado. `id` inexistente (ativo ou não): 404 `TICKET_NOT_FOUND` | RN-11, RN-38 |

Validações do cadastro: `id` positivo e informado pelo mantenedor (vem do `chamado.yml`); `title` obrigatório (até 150 caracteres); `shortDescription` obrigatória (até 500); `type` e `difficulty` com os valores dos enums; `templateRepositoryUrl` no formato `https://github.com/<dono>/<repo>` (por `@Pattern`, porque `ticket` não pode usar o módulo `github`); até 10 tags, cada uma em minúsculas `[a-z0-9-]` com até 50 caracteres (as que ainda não existem são criadas). O cadastro **não** consulta o GitHub. Desativar nunca apaga nada: o chamado some do catálogo e das listas de disponíveis, mas continua no histórico de quem o concluiu e pode ser concluído por quem já o iniciou.

## 8. Quando um estado só pode ser alcançado por um caminho

| Ação | Só funciona se... | Caso contrário |
|---|---|---|
| `start` | O chamado existe, está ativo e o usuário **não tem** registro dele | 404 ou 409 |
| `complete` | O `UserTicket` existe e está `IN_PROGRESS` | 404 ou 409 |
| `solution` (editar) | O `UserTicket` existe e está `COMPLETED` | 404 ou 409 |

## 9. Códigos de status e erros

| Status | Quando |
|---|---|
| 200 OK | Leituras e atualizações bem-sucedidas |
| 201 Created | `start` criou o registro |
| 204 No Content | `DELETE /api/me` bem-sucedido |
| 400 Bad Request | Corpo ou parâmetro malformado (ex.: `difficulty` ausente ou inválido) |
| 401 Unauthorized | Rota de `/api/me` sem token, com token inválido ou expirado, ou refresh token inválido |
| 404 Not Found | Chamado inexistente ou inativo, ou perfil inexistente |
| 429 Too Many Requests | Atualização do selo de CI pedida antes de 1 minuto da última |
| 403 Forbidden | Usuário autenticado sem permissão para a rota (`/api/admin/**` sem ser mantenedor) |
| 409 Conflict | Transição de estado inválida (ex.: iniciar de novo, concluir sem iniciar) |
| 422 Unprocessable Entity | O link da solução foi recusado pelas regras de negócio |
| 503 Service Unavailable | A API do GitHub está indisponível (RN-24) |

Formato de erro, igual em toda a API:

```json
{
  "timestamp": "2026-12-08T21:40:00Z",
  "status": 422,
  "code": "REPOSITORY_NOT_FROM_TEMPLATE",
  "message": "O repositório não foi criado a partir do template deste chamado.",
  "path": "/api/me/tickets/12/complete"
}
```

O campo `code` é estável e pensado para quem consome a API. O texto de `message` pode mudar.

| `code` | Status | Regra |
|---|---|---|
| `TICKET_NOT_FOUND` | 404 | RN-09, RN-11 |
| `TICKET_ALREADY_EXISTS` | 409 | RN-38: já existe um chamado com esse `id` |
| `FORBIDDEN` | 403 | RN-37: usuário autenticado sem permissão (não é mantenedor) |
| `ACCOUNT_DELETION_NOT_CONFIRMED` | 422 | RN-40: o `confirmUsername` não bate com o username da conta |
| `TICKET_ALREADY_STARTED` | 409 | RN-13, RN-14 |
| `TICKET_NOT_IN_PROGRESS` | 409 | RN-16 |
| `TICKET_NOT_COMPLETED` | 409 | RN-25 |
| `TICKET_CONCURRENT_UPDATE` | 409 | Duas alterações simultâneas no mesmo registro (conflito de `@Version`) em `PUT .../solution` ou `ci/refresh` |
| `INVALID_REPOSITORY_URL` | 422 | RN-20 |
| `REPOSITORY_NOT_FOUND_OR_PRIVATE` | 422 | RN-21 |
| `REPOSITORY_NOT_FROM_TEMPLATE` | 422 | RN-22 |
| `GITHUB_UNAVAILABLE` | 503 | RN-24 |
| `CI_REFRESH_TOO_SOON` | 429 | RN-41 |
| `TOKEN_EXPIRED` | 401 | Access token expirou: o cliente deve chamar `/api/auth/refresh` |
| `INVALID_TOKEN` | 401 | Access token ausente, malformado ou com assinatura inválida |
| `INVALID_REFRESH_TOKEN` | 401 | Refresh token ausente, expirado, revogado ou já usado |

## 10. Paginação

As listagens usam o mesmo formato:

```json
{
  "content": [ { "id": 1, "title": "...", "shortDescription": "...", "type": "BUG", "difficulty": "EASY", "tags": ["jpa", "transacoes"] } ],
  "page": 0,
  "size": 10,
  "totalElements": 27,
  "totalPages": 3
}
```

`page` começa em 0. O tamanho padrão é 10 (RN-10).

## 11. Exclusão de conta sem dependência entre módulos

`DELETE /api/me` precisa apagar o `User` e todos os `UserTicket` dele. Mas `progress` depende de `user`, então `user` não pode chamar `progress` (isso seria um ciclo).

Solução: as chaves estrangeiras de `user_ticket` e de `refresh_token` para `app_user` (tabela do `User`) são criadas com **exclusão em cascata** no banco (`ON DELETE CASCADE`). O `UserService` apaga só o usuário, e o PostgreSQL remove os registros de progresso e os refresh tokens junto. Isso mantém as dependências do documento (seção 3) intactas.

**Cookie e token depois da exclusão.** O módulo `user` não pode depender de `authentication`, então `DELETE /api/me` **não** limpa o cookie do refresh token. O front-end chama `POST /api/auth/logout` em seguida (público e idempotente). Se não chamar, o próximo `refresh` falha com 401 `INVALID_REFRESH_TOKEN` (a linha foi apagada em cascata) e limpa o cookie. O access token emitido antes continua válido por até 15 minutos, mas sem efeito: `GET /api/me` responde 404 `USER_NOT_FOUND`, `start` responde 401 `INVALID_TOKEN`, e as demais rotas de `/api/me/tickets` respondem 404 (`complete`, `solution`, `ci/refresh`) ou vazio (listagem própria); a listagem de disponíveis mostra o catálogo. Nada de outra pessoa é exposto.

## 12. Decisões da Parte 2

| # | Decisão |
|---|---|
| A-09 | Duas listagens: pública em `/api/tickets` e do usuário em `/api/me/tickets/available` |
| A-10 | Rotas do usuário ficam sob `/api/me`, sem id de usuário na URL |
| A-11 | Ações de estado são `POST .../start` e `POST .../complete`; edição do link é `PUT .../solution` |
| A-12 | Erros seguem um formato único, com `code` estável |
| A-13 | Transição de estado inválida responde 409; link recusado responde 422; GitHub fora do ar responde 503 |
| A-14 | Exclusão de conta usa `ON DELETE CASCADE` no banco, sem acoplar `user` a `progress` |

## 13. Em aberto (Parte 2)

- Rotas administrativas e identificação de mantenedores: resolvidas na Parte 7 (seção 35).

## 14. Parte 3: Login com GitHub, JWT e refresh token

O login usa o fluxo OAuth 2.0 **Authorization Code**: a plataforma nunca vê a senha do usuário, quem autentica é o GitHub. Depois do login, a API deixa de depender de sessão e passa a trabalhar com dois tokens: um **access token** (JWT, curto) e um **refresh token** (longo, guardado no banco).

```mermaid
sequenceDiagram
    participant N as Navegador
    participant A as API Chama o Dev
    participant G as GitHub

    N->>A: GET /oauth2/authorization/github
    A-->>N: redireciona para o GitHub (client_id, scope, state)
    N->>G: usuário entra e autoriza o app
    G-->>N: redireciona para /login/oauth2/code/github?code=...&state=...
    N->>A: GET /login/oauth2/code/github?code=...&state=...
    A->>G: troca o code por um token (usa o client_secret)
    A->>G: GET api.github.com/user
    G-->>A: id, login, name, avatar_url
    Note over A: cria ou atualiza o User e gera o refresh token
    A-->>N: Set-Cookie refresh_token + redireciona para a URL final
    N->>A: POST /api/auth/refresh (cookie enviado sozinho)
    A-->>N: 200 { accessToken, expiresIn } + novo refresh token no cookie
    N->>A: GET /api/me (Authorization: Bearer accessToken)
    A-->>N: dados do usuário logado
    Note over N,A: 15 min depois: 401 TOKEN_EXPIRED, e o cliente chama /api/auth/refresh de novo
```

Pontos importantes:
- O `code` é de uso único e vida curta, e a troca por token acontece **de servidor para servidor**, onde o `client_secret` está seguro.
- O `state` é um valor aleatório gerado pela API e conferido na volta. Ele impede um login forjado.
- O token do GitHub é usado **só** para buscar os dados do usuário durante o login. A plataforma não o guarda.
- O Spring guarda uma sessão **temporária** só durante essa troca com o GitHub (é onde ele lembra do `state`). Ao fim do login, essa sessão é invalidada, e a API segue sem estado.

## 15. Dois tokens, dois papéis

| | Access token | Refresh token |
|---|---|---|
| Formato | JWT assinado (HS256) | String aleatória opaca (256 bits), **não** é JWT |
| Validade | 15 minutos | 14 dias |
| Para que serve | Autenticar cada chamada à API | Obter um novo access token sem novo login |
| Como viaja | Cabeçalho `Authorization: Bearer ...` | Cookie `refresh_token` (`HttpOnly`, `Secure` em produção, `SameSite=Lax`, `Path=/api/auth`) |
| Onde fica | Memória do cliente | Cookie no navegador e **hash** no banco |
| Validação | Só pela assinatura, **sem consultar o banco** | Consulta ao banco a cada uso |
| Dura quanto | Expira sozinho | Rotaciona a cada uso e pode ser revogado |

**Claims do access token:** `sub` (id interno do usuário), `username`, `iss`, `iat`, `exp`. Nada sensível. A chave de assinatura fica na variável de ambiente `JWT_SECRET` (mínimo de 32 bytes).

**Por que o refresh token é guardado como hash:** se alguém vazar o banco, os hashes não servem para renovar sessões. É o mesmo princípio do hash de senha.

Tabela técnica `refresh_token` (não é entidade de domínio):

| Campo | Observação |
|---|---|
| `id` | Identificador interno |
| `user_id` | FK para `app_user` com `ON DELETE CASCADE` |
| `token_hash` | SHA-256 do token, único |
| `created_at` | |
| `expires_at` | Criação mais 14 dias |
| `revoked_at` | Nulo enquanto o token estiver ativo |

**Propriedades da autenticação** (`application.yml`):

| Propriedade | Valor | Observação |
|---|---|---|
| `app.security.issuer` | `chama-o-dev` | Claim `iss` do JWT |
| `app.security.jwt-secret` | `${JWT_SECRET}` | Base64, mínimo de 32 bytes. Sem valor padrão: sem ela a aplicação não sobe |
| `app.security.access-token-ttl` / `refresh-token-ttl` | `15m` / `14d` | |
| `app.security.cookie-secure` | `true` (padrão) | Flag `Secure` do cookie. `false` só no perfil `dev` e nos testes |
| `app.frontend.redirect-url` | `http://localhost:5173/auth/callback` | Destino depois do login (e do login que falha, com `?error=login_failed`) |
| `spring.security.oauth2.client.registration.github` | `${GITHUB_CLIENT_ID}`, `${GITHUB_CLIENT_SECRET}`, escopo `read:user` | Sem valor padrão |

## 16. As peças no Spring

| Peça | Módulo | O que faz |
|---|---|---|
| `SecurityConfig` | `shared.config` | Duas cadeias de filtros (seção 18): a da API (JWT, sem sessão, 401 em JSON) e a do login (`oauth2Login`). **Não importa classes de `authentication`**: recebe os beans pelos tipos do Spring Security |
| `JsonSecurityErrorHandler` | `shared.security` | Escreve os 401 (`INVALID_TOKEN`, `TOKEN_EXPIRED`) e o 403 (`FORBIDDEN`) no formato de erro da API |
| `AuthenticatedUser` | `shared.security` | Principal (`id`, `username`) entregue por `@AuthenticationPrincipal`. Fica em `shared` para `user` e `progress` o usarem sem depender de `authentication` |
| `GitHubOAuth2UserService` | `authentication.service` | Chamado pelo Spring depois que o GitHub devolve os dados. Valida `id` e `login`, extrai `name` e `avatar_url` e chama `UserService.upsert` |
| `GitHubLoginUser` | `authentication.service` | Principal do login: carrega o `User` interno até o handler de sucesso |
| `OAuth2LoginSuccessHandler` | `authentication.service` | Ao fim do login: gera o refresh token, grava o cookie, invalida a sessão temporária e redireciona |
| `OAuth2LoginFailureHandler` | `authentication.service` | Login negado ou inválido: redireciona ao front com `?error=login_failed`, sem cookie e sem detalhes |
| `JwtService` | `authentication.service` | Gera o access token e fornece o decodificador (exposto como bean `JwtDecoder`) |
| `AuthenticatedUserJwtConverter` | `authentication.service` | Transforma o JWT em `AuthenticatedUser` (`sub` vira o id); `sub` ou `username` inválidos viram 401 |
| `RefreshTokenService` | `authentication.service` | Gera, rotaciona (devolve `Optional`, sem lançar exceção, para o `revokeAllByUserId` não ser desfeito), revoga e apaga os expirados |
| `RefreshTokenCookies` | `authentication.service` | Único lugar que monta e apaga o cookie `refresh_token` |
| `RefreshTokenPurgeJob` | `authentication.service` | `@Scheduled` diário (03:00 UTC) que apaga só os refresh tokens vencidos |
| `RefreshToken` e `RefreshTokenRepository` | `authentication` | Persistência dos refresh tokens (`revokeIfActive` é um UPDATE condicional atômico) |
| `AuthController` | `authentication.controller` | `POST /api/auth/refresh` e `POST /api/auth/logout` |
| `UserController` | `user.controller` | `GET /api/me` |
| `UserService.upsert(...)` | `user.service` | Cria o `User` no primeiro login ou atualiza `username`, `name` e `avatarUrl` |

Dependência: `authentication → user` (já prevista na seção 3). Nos controllers de `/api/me`, o usuário logado chega por `@AuthenticationPrincipal`, extraído do `sub` do JWT. Nenhuma rota recebe id de usuário na URL (A-10).

## 17. Configuração no GitHub

1. Registrar um **OAuth App** em GitHub → Settings → Developer settings → OAuth Apps.
2. Preencher a **Authorization callback URL**: `http://localhost:8080/login/oauth2/code/github` (desenvolvimento).
3. Copiar o `client-id` e gerar o `client-secret`.
4. Criar **dois OAuth Apps**: desenvolvimento e produção, cada um com callback URL e chaves próprias.
5. Guardar `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` e `JWT_SECRET` em **variáveis de ambiente**, nunca no repositório.

**Escopo pedido:** `read:user` (dados públicos do perfil). Não se pede e-mail (RN-04).

| GitHub | Campo do `User` |
|---|---|
| `id` | `githubId` |
| `login` | `username` |
| `name` | `name` |
| `avatar_url` | `avatarUrl` |

## 18. Segurança das rotas

| Rotas | Acesso |
|---|---|
| `GET /api/tickets/**`, `GET /api/profiles/**` | Público |
| `/oauth2/**`, `/login/**`, `/error`, `GET /actuator/health` | Público (login e verificação de saúde) |
| `POST /api/auth/refresh`, `POST /api/auth/logout` | Público, mas exigem o cookie do refresh token. O cabeçalho `Authorization` é **ignorado** nessas duas rotas |
| `/api/me/**` | Exige access token válido |
| `/api/admin/**` | Só **mantenedores** (autoridade `ROLE_MAINTAINER`, vinda do claim `roles` do access token). Sem token: 401. Usuário comum: 403 `FORBIDDEN` (seção 35) |
| Qualquer outra rota fora de `/api` | Negada; sem login, responde 404 (nunca redireciona) |

**Duas cadeias de filtros.** A cadeia da API (`/api/**`) é sem sessão, sem CSRF e valida o JWT. A cadeia do login (todo o resto) usa `oauth2Login` e só guarda uma sessão temporária durante o login. A página de login que o Spring geraria foi desativada: `/login` não existe.

**Por que o `Authorization` é ignorado em `refresh` e `logout`:** o Spring valida qualquer `Bearer` que chegue, mesmo em rota pública. Sem essa exceção, um access token vencido derrubaria o `refresh`, que é justamente a chamada que o cliente faz quando o token vence.

Duas configurações que **não** são o padrão do Spring e precisam ser feitas de propósito:
- **Sem redirecionamento para tela de login.** Quem chega sem token válido recebe **401 em JSON** (`INVALID_TOKEN` ou `TOKEN_EXPIRED`), nunca um redirecionamento.
- **API sem sessão.** As rotas `/api/**` não criam nem usam sessão.

**CSRF:** o access token viaja no cabeçalho `Authorization`, que o navegador não anexa sozinho, então as rotas de `/api/**` não sofrem CSRF e a proteção fica desligada nelas. Os dois endpoints que usam cookie (`refresh` e `logout`) aceitam só `POST` e o cookie é `SameSite=Lax`, então um site externo não consegue disparar o envio do cookie.

## 19. Renovação e logout

**Renovação (`POST /api/auth/refresh`):**

```
1. Lê o cookie e calcula o hash
2. Hash não existe no banco ──────────────▶ 401 INVALID_REFRESH_TOKEN
3. Token já revogado (alguém reusou) ─────▶ revoga TODOS os tokens do usuário
                                           e responde 401 INVALID_REFRESH_TOKEN
4. Token expirado ────────────────────────▶ 401 INVALID_REFRESH_TOKEN
5. Tudo certo:
     marca o token atual como revogado
     cria um novo refresh token (novo cookie)
     gera um novo access token
     responde 200 { accessToken, expiresIn }
```

Isso é **rotação de refresh token**: cada token só vale uma vez. Se um token roubado for usado depois do original (ou vice-versa), o reuso é detectado no passo 3, e todas as sessões do usuário são derrubadas, o que obriga a um novo login com o GitHub. A operação roda numa transação.

**Logout (`POST /api/auth/logout`):** revoga o refresh token do cookie, limpa o cookie e responde 204.

**Limite aceito no MVP:** o access token é *stateless* e não pode ser cancelado. Depois do logout, ele continua válido até expirar (no máximo 15 minutos). É o preço de validar o token sem consultar o banco.

## 20. Primeiro login e logins seguintes

```
Chegou um login do GitHub (githubId = 987)
        │
        ▼
  Existe User com githubId 987?
     ├── sim → atualiza username, name e avatarUrl (RN-02)
     └── não → cria o User (RN-03)
        │
        ▼
  Gera o refresh token e grava o cookie
```

Se dois logins do mesmo usuário chegarem juntos no primeiro acesso, os dois podem tentar criar o `User`. A restrição de unicidade do `githubId` barra o segundo, e o serviço trata o erro buscando o usuário recém-criado. Quem garante a regra é o banco, não só o código.

## 21. Decisões da Parte 3

| # | Decisão |
|---|---|
| A-15 | Login com `oauth2Login()` do Spring Security (Authorization Code) |
| A-16 | Escopo `read:user`, sem e-mail |
| A-17 | O token do GitHub é usado só durante o login e não é guardado |
| A-18 | **JWT (access token) + refresh token**, sem sessão na API. Escolha do Breno |
| A-19 | Access token: JWT HS256, 15 minutos. Refresh token: opaco, 14 dias, rotativo, só o hash no banco |
| A-20 | Refresh token em cookie `HttpOnly`, `Path=/api/auth`, `SameSite=Lax` |
| A-21 | Reuso de refresh token revogado derruba todas as sessões do usuário |
| A-22 | Rotas protegidas respondem 401 em JSON, nunca redirecionam |
| A-23 | Dois OAuth Apps (desenvolvimento e produção), chaves em variáveis de ambiente |
| A-24 | Criação do usuário protegida pela unicidade de `githubId` no banco |
| A-25 | CSRF desligado em `/api/**` (autenticação por cabeçalho); endpoints de cookie só aceitam `POST` |
| A-37 | `SecurityConfig` com duas cadeias de filtros (API sem sessão; login com sessão temporária) |
| A-38 | `SecurityConfig` (em `shared`) não importa classes de `authentication`: recebe os beans pelos tipos do Spring Security, o que evita o ciclo `shared` ↔ `authentication`. `AuthenticatedUser` fica em `shared.security` |
| A-39 | `app.security.cookie-secure` tem padrão `true`; só o perfil `dev` e os testes usam `false` |
| A-40 | `Authorization` ignorado em `/api/auth/refresh` e `/api/auth/logout` |
| A-41 | Login que falha redireciona ao front com `?error=login_failed`, sem cookie e sem detalhes |
| A-42 | `/api/admin/**` negado a todos até definirmos os mantenedores (**substituída pela A-68**); `GET /actuator/health` público |
| A-43 | A limpeza diária apaga só refresh tokens vencidos; os revogados ainda válidos ficam para detectar reuso (A-21) |
| A-44 | `RefreshTokenService.rotate` devolve `Optional` em vez de lançar exceção, para a revogação geral não ser desfeita pelo rollback |
| A-45 | Não haverá página de desenvolvimento para obter o access token: o front-end entra em seguida e resolve isso |

## 22. Em aberto (Parte 3)

Resolvidos na implementação: validar o JWT com o suporte de *resource server* do Spring; URL de redirecionamento depois do login (`app.frontend.redirect-url`); limpeza periódica de refresh tokens expirados; primeiro access token em desenvolvimento (sem página de apoio, A-45).

- **Onde o front-end é hospedado.** Se ficar no mesmo site da API (mesmo domínio ou subdomínios, ou atrás de um proxy reverso na mesma origem), o cookie `SameSite=Lax` funciona e o CORS fica simples. Em sites diferentes seria preciso `SameSite=None; Secure` e CORS com credenciais. Recomendação: mesmo site. O CORS foi configurado na fase 10, desligado por padrão (seção 36.2).
- Como identificar mantenedores em `/api/admin/**`: resolvido (A-66 a A-68, seção 35).
- **Conta apagada com access token ainda válido:** resolvido (seção 11). `GET /api/me` continua 404 `USER_NOT_FOUND` até o token expirar (no máximo 15 minutos).
- HS256 (uma só aplicação) ou RS256 (se outros serviços precisarem verificar o token), quando houver mais de um serviço.
- O job de limpeza assume uma só instância da aplicação. Com várias, o `DELETE` é idempotente (só repete o trabalho); um lock só seria necessário se isso virasse problema.

## 23. Parte 4: Integração com a API do GitHub

O módulo `github` faz duas consultas à API REST do GitHub quando um chamado é concluído (ou o link é editado): **validar o repositório** e **ler o resultado do CI**. Elas têm pesos diferentes.

| | Validar o repositório | Ler o CI |
|---|---|---|
| Regras | RN-20, RN-21, RN-22 | RN-26, RN-27, RN-28 |
| Pode bloquear a conclusão? | **Sim** (repositório inválido ou GitHub fora do ar) | **Não**, é só informativo |
| Se o GitHub falhar | 503 `GITHUB_UNAVAILABLE` (RN-24) | Selo `UNAVAILABLE` e a conclusão segue |

## 24. As duas chamadas ao GitHub

**1. Dados do repositório:** `GET /repos/{owner}/{repo}`

Campos usados na resposta:

| Campo | Para quê |
|---|---|
| `private` | Recusar repositório privado (RN-21) |
| `template_repository.full_name` | Conferir se veio do template do chamado (RN-22). É `null` se o repositório não foi gerado de um template |
| `default_branch` | Saber qual é o branch principal para ler o CI (RN-26). O usuário pode usar `main` ou `master` |

Resposta 404 significa que o repositório não existe ou é privado. A plataforma trata os dois casos igual (`REPOSITORY_NOT_FOUND_OR_PRIVATE`), porque do lado de fora o GitHub também não diferencia.

**2. Último CI:** `GET /repos/{owner}/{repo}/actions/workflows/ci.yml/runs?branch={default_branch}&status=completed&per_page=1`

O nome `ci.yml` vem do Padrão de Chamado (documento 02, seção 7): todo chamado tem o mesmo workflow com o mesmo nome. Isso permite perguntar pelo workflow certo, mesmo que o usuário crie outros.

Como a resposta vira selo (RN-27):

| `conclusion` do último run concluído | Selo |
|---|---|
| `success` | `PASSING` |
| `failure`, `timed_out`, `startup_failure` | `FAILING` |
| Qualquer outro valor (`cancelled`, `skipped`, `neutral`...), nenhum run, ou erro na consulta | `UNAVAILABLE` |

Só entra o último run **concluído**. Um run ainda em andamento é ignorado.

Todas as chamadas levam os cabeçalhos `Accept: application/vnd.github+json`, `X-GitHub-Api-Version` e `User-Agent` (o GitHub exige o `User-Agent`).

## 25. Interpretando o link (RN-20)

O link do usuário **nunca** é chamado diretamente. A plataforma extrai `owner` e `repo` dele e monta a URL da API por conta própria.

```
https://github.com/obrenoxs/chamado-001-estorno   ──▶ owner = obrenoxs
                                                      repo  = chamado-001-estorno
                                                      chamada: https://api.github.com/repos/obrenoxs/chamado-001-estorno
```

- Formato aceito: `https://github.com/<owner>/<repo>`, com barra final ou `.git` opcionais (a plataforma normaliza e guarda sem eles).
- Qualquer outro formato é recusado com `INVALID_REPOSITORY_URL`: outro domínio, caminhos extras como `/tree/main` ou `/pull/3`, ou `http` sem o `s`.
- **Segurança:** como o host é sempre `api.github.com` e só `owner` e `repo` (validados por regra de caracteres) entram na URL, o usuário não consegue fazer o servidor chamar um endereço qualquer (ataque de SSRF).

## 26. Quem faz o quê (módulo `github`)

O módulo `github` **não conhece o domínio** (A-05): ele devolve fatos, e o `progress` decide o que fazer com eles.

| Classe | Módulo | Responsabilidade |
|---|---|---|
| `GitHubRepositoryRef` | `github.dto` | Valor com `owner` e `repo`. Faz o *parse* do link e recusa formatos inválidos |
| `GitHubRepositoryInfo` | `github.dto` | Fatos do repositório: `fullName`, `isPrivate`, `defaultBranch`, `isTemplate` e `templateFullName` (nulo quando o repositório não foi gerado de um template) |
| `GitHubWorkflowRun` | `github.dto` | Fatos do último run: `status` e `conclusion` (texto cru do GitHub) |
| `GitHubApiProperties` | `github.config` | Propriedades `github.api.*` tipadas e validadas. O `toString()` nunca imprime o token |
| `GitHubClientConfig` | `github.config` | Cria o `RestClient` do módulo: URL base, timeouts e cabeçalhos fixos. Só envia `Authorization` se houver token |
| `GitHubClient` | `github.client` | Faz as chamadas HTTP com `RestClient`. Traduz erros de rede em exceções técnicas |
| `GitHubService` | `github.service` | API do módulo: `getRepository(ref)` e `getLatestCompletedRun(ref, branch)` |

Exceções técnicas do módulo `github`:

| Exceção | Quando |
|---|---|
| `InvalidRepositoryUrlException` | O link não segue o formato |
| `RepositoryNotFoundException` | O GitHub respondeu 404 |
| `GitHubUnavailableException` | Timeout, erro 5xx, limite de requisições esgotado ou falha de rede |

Como o `GitHubClient` traduz as respostas do GitHub:

| Resposta | Resultado |
|---|---|
| 200 | Fatos crus (DTOs do módulo) |
| 404 ao consultar o repositório | `RepositoryNotFoundException` |
| Redirecionamento (301) | `RepositoryNotFoundException`. O client **não segue** redirecionamentos, para nunca sair de `api.github.com` |
| 403 ou 429 com `X-RateLimit-Remaining: 0` | `GitHubUnavailableException` (limite esgotado) |
| 403 sem limite esgotado, 401, 422 e outros 4xx, 5xx | `GitHubUnavailableException`. O 401 (token inválido) gera um log de erro, sem o token |
| Timeout ou falha de rede | `GitHubUnavailableException`, com a causa original |
| CI: lista de execuções vazia | `Optional.empty()`. Não é erro: o aluno ainda não rodou o CI |
| CI: 404 (workflow inexistente) | `Optional.empty()` |

O `progress` captura essas exceções e as converte nos códigos da API (`INVALID_REPOSITORY_URL`, `REPOSITORY_NOT_FOUND_OR_PRIVATE`, `GITHUB_UNAVAILABLE`). O mapeamento do texto do GitHub para `CiStatus` também é feito no `progress`, porque `CiStatus` pertence a ele.

## 27. O fluxo de concluir um chamado

```
POST /api/me/tickets/{id}/complete  { "solutionUrl": "..." }
        │
 1. Carrega o UserTicket do usuário ──── não existe ou não está IN_PROGRESS ─▶ 404 / 409
 2. Interpreta o link (RN-20) ────────── formato inválido ─────────────────▶ 422 INVALID_REPOSITORY_URL
 3. GET /repos/{owner}/{repo}
       404 ──────────────────────────────────────────────────────────────▶ 422 REPOSITORY_NOT_FOUND_OR_PRIVATE
       private = true ───────────────────────────────────────────────────▶ 422 REPOSITORY_NOT_FOUND_OR_PRIVATE
       template_repository diferente do template do chamado ─────────────▶ 422 REPOSITORY_NOT_FROM_TEMPLATE
       GitHub fora do ar ────────────────────────────────────────────────▶ 503 GITHUB_UNAVAILABLE
 4. GET .../actions/workflows/ci.yml/runs ─ qualquer falha vira UNAVAILABLE, sem bloquear
 5. Transação curta: recarrega o UserTicket, confere o estado de novo e grava
       link normalizado, completedAt = agora, ciStatus, ciCheckedAt = agora
        │
        ▼
     200 com o chamado concluído
```

A edição do link (`PUT .../solution`, RN-25) usa o mesmo fluxo, mas parte de um `UserTicket` em `COMPLETED`.

**Regra importante: nunca chamar o GitHub dentro da transação do banco.** Durante os passos 2 a 4 não há transação aberta. Se a chamada ficasse dentro dela, a conexão com o PostgreSQL ficaria presa enquanto o servidor espera a resposta de uma API externa, e várias conclusões simultâneas poderiam esgotar o pool de conexões.

Por isso o passo 5 **confere o estado de novo**: entre o passo 1 e o 5, o usuário pode ter clicado duas vezes em concluir. A segunda requisição encontra o chamado já `COMPLETED` e recebe 409. Um campo de versão (`@Version`, bloqueio otimista) em `UserTicket` protege contra duas edições simultâneas.

## 28. Atualizar o selo sob demanda (RN-29, RN-41)

Quem conclui logo depois de dar o *push* costuma encontrar o CI ainda rodando, e o selo nasce `UNAVAILABLE`. Por isso existe `POST /api/me/tickets/{ticketId}/ci/refresh`:

1. O `UserTicket` precisa estar `COMPLETED` (senão 409).
2. Se `ciCheckedAt` tem menos de 1 minuto, responde 429 `CI_REFRESH_TOO_SOON`.
3. Faz **duas** chamadas ao GitHub, usando o link já salvo: `GET /repos/{owner}/{repo}` (para obter o `default_branch` atual, que pode ter mudado) e depois a leitura do CI (passo 4 acima).
4. Grava o novo `ciStatus` e `ciCheckedAt`. Se o GitHub falhar (indisponível), mantém o valor anterior e responde 503. Se o repositório sumiu, ficou privado ou não há nenhum run concluído, grava `UNAVAILABLE` e responde 200.

O intervalo de 1 minuto protege o limite de requisições do GitHub (seção 29). Quando o front-end estiver pronto, o botão "atualizar selo" pode mostrar esse tempo de espera.

## 29. Limite de requisições e credencial

O GitHub limita as chamadas: sem credencial, **60 por hora por IP**, o que é muito pouco para uma plataforma. Com credencial, o limite sobe para **5.000 por hora**. Cada conclusão gasta **2 chamadas** (repositório e CI), então 5.000/h comporta cerca de 2.500 conclusões por hora, muito mais do que o MVP precisa.

| Opção | Comentário |
|---|---|
| **Personal Access Token fine-grained** (proposta para o MVP) | Simples. Criado em uma conta dos mantenedores, com acesso **somente leitura a repositórios públicos** e nenhuma outra permissão. Guardado em `GITHUB_API_TOKEN` |
| GitHub App | Mais correto para produção e não depende de uma conta pessoal, mas dá mais trabalho de configuração |

Esse token **não é** o token do usuário: a plataforma não guarda o token do login (A-17). Ele nunca vai para os logs nem para o front-end.

Se o limite esgotar, o GitHub responde 403 ou 429 com o cabeçalho `X-RateLimit-Remaining: 0`. O `GitHubClient` trata isso como `GitHubUnavailableException`.

Configuração do módulo (`application.yml`):

| Propriedade | Valor padrão |
|---|---|
| `github.api.base-url` | `https://api.github.com` |
| `github.api.token` | `${GITHUB_API_TOKEN:}` (vazio por padrão: sem token a chamada vai sem credencial, limitada a 60 por hora) |
| `github.api.connect-timeout` | 3 s |
| `github.api.read-timeout` | 5 s |
| `github.api.workflow-file` | `ci.yml` |

**Token colado errado.** Espaços e quebras de linha nas pontas do token são removidos. Caractere inválido no meio impede a aplicação de subir, com o nome da variável na mensagem e sem o valor. Motivo: o cliente HTTP recusa o cabeçalho e escreve o valor inteiro na mensagem da exceção, que ia para o log.

A versão da API é fixada no cabeçalho `X-GitHub-Api-Version: 2022-11-28`. Existe uma versão mais nova (`2026-03-10`), que fica para uma atualização futura, depois de ler a lista de mudanças incompatíveis.

Sem tentativas automáticas (*retry*) no MVP: se falhar, o usuário tenta de novo (RN-24).

## 30. Decisões da Parte 4

| # | Decisão |
|---|---|
| A-26 | Duas consultas ao GitHub: repositório (bloqueia) e CI (informativo) |
| A-27 | O CI é lido pelo workflow `ci.yml` no branch padrão do repositório, último run **concluído** |
| A-28 | O link do usuário nunca é chamado; só `owner` e `repo`, validados, entram na URL da API |
| A-29 | O módulo `github` devolve fatos crus; o `progress` converte para `CiStatus` e para os códigos de erro |
| A-30 | Nenhuma chamada ao GitHub dentro de transação de banco |
| A-31 | A transação final confere o estado de novo e usa bloqueio otimista (`@Version`) |
| A-32 | Rota `POST /api/me/tickets/{ticketId}/ci/refresh` com intervalo mínimo de 1 minuto (RN-41) |
| A-33 | Credencial do servidor: PAT fine-grained só leitura em repositórios públicos; GitHub App depois |
| A-34 | Sem retry automático no MVP; timeouts de 3 s (conexão) e 5 s (leitura) |
| A-35 | O `GitHubClient` não segue redirecionamentos; um 301 vale como repositório não encontrado |
| A-36 | CI sem nenhuma execução (lista vazia ou workflow inexistente) é uma resposta válida (`Optional.empty()`), não um erro |

## 31. Em aberto (Parte 4)

- Se o repositório de template for **renomeado ou transferido**, o `full_name` muda e a comparação da RN-22 falha. Alternativa: comparar pelo **id** do repositório de template, guardado no `Ticket`. A resposta da API traz também `template_repository.id`, então a comparação por id é viável. A decidir se vale o campo extra.
- Se vale ganhar um selo `RUNNING` ("CI em andamento"), em vez de usar `UNAVAILABLE` para esse caso.
- Atualização automática periódica do selo (tarefa agendada), em vez de só sob demanda.
- Trocar o PAT por um GitHub App antes de abrir para outros usuários.

## 32. Validação com a API real (2026-12-26)

Teste manual contra o GitHub, com o chamado 001 publicado, um token fine-grained somente leitura de repositórios públicos e uma cópia gerada a partir do template (apagada depois do teste).

| Consulta | Resultado |
|---|---|
| Repositório do template (`chamaodev-chamados/chamado-001-estorno-de-pedido`) | `is_template: true`, `default_branch: main`, `private: false`, **sem** `template_repository` |
| Cópia gerada do template | `is_template: false`, `default_branch: main`, `template_repository.full_name` igual ao do template (e `template_repository.id` presente) |
| Último run concluído do `ci.yml` na cópia, com o token | Funciona: `total_count: 1`, `status: completed`, `conclusion: failure` (o CI vermelho do BUG, como esperado). O CI rodou sozinho na criação da cópia |
| Limite de requisições com o token | `X-RateLimit-Limit: 5000` |
| Limite sem token | Não medido. Vale o valor documentado pelo GitHub (60 por hora) |
| Repositório privado de soluções, com o token | `404 Not Found`: o token **não enxerga** o repositório privado |

Conclusões:

- O PAT fine-grained, sem nenhuma permissão extra, lê `actions/runs` de repositórios públicos. Fica resolvida a dúvida que estava em aberto na Parte 4.
- Os campos usados pelo módulo (`full_name`, `private`, `default_branch`, `is_template`, `template_repository.full_name`, `workflow_runs[].status` e `conclusion`) existem com os nomes esperados.
- O princípio do menor privilégio foi verificado na prática: o token da plataforma não acessa o repositório privado de soluções.

## 33. Parte 5: Progresso do usuário (módulo `progress`)

Implementada na fase 7. O `ProgressService` junta `user`, `ticket` e `github` e guarda o `UserTicket` (tabela `user_ticket`, migração `V4`).

### 33.1 O registro `UserTicket`

- Estados: `IN_PROGRESS` e `COMPLETED`. Quem muda o estado é a própria entidade, por métodos com nome de regra (`start`, `complete`, `updateSolution`, `updateCi`), que recusam transições inválidas.
- O banco repete as regras como segunda barreira: `UNIQUE (user_id, ticket_id)`, `CHECK` do estado, do selo de CI, de "em andamento" (sem dados de conclusão) e de "concluído" (link, selo, datas e `completed_at >= started_at`).
- `@Version` protege contra alterações simultâneas.

### 33.2 O `UserTicketWriter` (transação curta)

O `ProgressService` **não** é `@Transactional` nos fluxos de escrita. Ele lê o contexto, valida e consulta o GitHub **sem transação**, e só então chama o `UserTicketWriter`, que abre uma transação curta: recarrega o registro, confere o estado de novo, chama o método da entidade e grava. Os erros de concorrência são traduzidos **fora** da transação, porque lançar exceção dentro dela a desfaz.

```
complete / updateSolution / refreshCi
  1. busca o registro do usuário do token ──── não existe ─▶ 404 TICKET_NOT_FOUND
  2. confere o estado ───────────────────────── errado ───▶ 409
  3. (refreshCi) confere o intervalo ────────── < 1 min ──▶ 429
  4. valida o link e consulta o GitHub (sem transação)
  5. writer: transação curta, reconfere o estado e grava
  6. fora da transação: conflito de estado ou de @Version ─▶ 409
```

### 33.3 Rotas e erros

| Rota | Sucesso | Erros principais |
|---|---|---|
| `GET /api/me/tickets/available` | 200 | 400 |
| `GET /api/me/tickets?status=` | 200 | 400 |
| `POST /{id}/start` | 201 | 404, 409 `TICKET_ALREADY_STARTED` |
| `POST /{id}/complete` | 200 | 400, 404, 409 `TICKET_NOT_IN_PROGRESS`, 422, 503 |
| `PUT /{id}/solution` | 200 | 400, 404, 409 `TICKET_NOT_COMPLETED` ou `TICKET_CONCURRENT_UPDATE`, 422, 503 |
| `POST /{id}/ci/refresh` | 200 | 404, 409 `TICKET_NOT_COMPLETED`, 429, 503 |

### 33.4 Decisões da Parte 5

A numeração começa em A-46 porque A-37 a A-45 já foram usadas pela Parte 3.

| # | Decisão |
|---|---|
| A-46 | Escritas do `progress` passam por um `UserTicketWriter` com transação curta; o service não é `@Transactional` nesses fluxos |
| A-47 | "O estado mudou entre a leitura e a gravação" é uma exceção interna própria (`UserTicketStateChangedException`), nunca `IllegalStateException`, para um bug não virar 409 |
| A-48 | Chamado desativado ainda pode ser concluído, editado e atualizado por quem já o iniciou: `TicketService.getIncludingInactive` |
| A-49 | Conflito de `@Version` vira 409 `TICKET_NOT_IN_PROGRESS` em `complete` e 409 `TICKET_CONCURRENT_UPDATE` em `PUT solution` e `ci/refresh` |
| A-50 | O registro é sempre buscado pelo usuário do token: o de outra pessoa dá o mesmo 404 de "não existe" (RN-06) |
| A-51 | `ci/refresh` faz duas chamadas ao GitHub; falha do GitHub mantém o valor e dá 503; repositório sumido, privado ou sem run grava `UNAVAILABLE`; `ciCheckedAt` é o instante depois das chamadas; exatamente 60 s já é permitido |
| A-52 | A violação de unicidade é reconhecida pelo nome da constraint (`uq_user_ticket_user_id_ticket_id`) e traduzida fora da transação |
| A-53 | `PUT solution` atualiza `completedAt` e `ciCheckedAt` para agora e nunca muda `startedAt`; reenviar o mesmo link é aceito |
| A-54 | `solutionUrl` aceita no máximo 300 caracteres e não pode ser vazio |
| A-55 | `CiStatusMapper`: só `success` é `PASSING`; `failure`, `timed_out` e `startup_failure` são `FAILING`; o resto é `UNAVAILABLE` |

### 33.5 Em aberto (Parte 5)

- `complete` e `PUT solution` consultam o GitHub a cada chamada, sem limite por usuário (só o `ci/refresh` tem o intervalo de 1 minuto). Avaliar um limite de taxa para proteger a cota do token.
- A plataforma confere que o repositório veio do template, mas não quem o criou.

## 34. Parte 6: Perfil público (módulo `profile`)

Implementada na fase 8. O `profile` **não tem tabela nem repository**: só junta o que `user` e `progress` já sabem.

```
GET /api/profiles/{username}          (público, sem token)
  ProfileController ─▶ ProfileService
        1. UserService.findByUsername        ─▶ UserSummaryResponse(id, username, name, avatarUrl)
        2. ProgressService.getCompletedSummary(id) ─▶ totais, tags e histórico (só COMPLETED)
        3. monta ProfileResponse (username, name, avatarUrl, stats, history); o id interno não sai
```

### 34.1 O que o perfil mostra

- `stats`: `totalCompleted`, `byDifficulty` e `byType` (sempre com **todas** as chaves, com zero quando não há), `tags` (união dos concluídos, sem repetição, em ordem alfabética). Tudo calculado na hora, nada gravado.
- `history`: um item por chamado concluído, do mais recente para o mais antigo, com `durationSeconds` (= `completedAt - startedAt`). Chamados desativados continuam nele. Sem paginação no MVP.
- Chamados `IN_PROGRESS` nunca aparecem. Nunca saem `id` interno nem `githubId`.
- Quem não concluiu nada recebe 200 com zeros e listas vazias. Perfil inexistente: 404 `USER_NOT_FOUND`.

### 34.2 Troca de nome no GitHub e `last_login_at`

O `username` só é atualizado no nosso banco quando a pessoa **loga**. Se A trocou de nome no GitHub e não logou de novo, e B passou a usar o nome antigo de A, duas linhas têm o mesmo `username`. Não criamos `UNIQUE` em `username`: ele quebraria o login de B. Em vez disso, `app_user.last_login_at` (migração `V5`, atualizado a cada login) desempata: **vale o login mais recente** (e, em empate, o maior `id`).

A busca é sem diferenciar maiúsculas, com `lower(username) = lower(?)`, e o índice `idx_app_user_username_lower` está sobre a mesma expressão (o `IgnoreCase` derivado do Spring Data usaria `upper`, que não aproveitaria o índice). Nomes fora do padrão do GitHub (`[A-Za-z0-9-]{1,39}`) dão 404 **sem consultar o banco**.

### 34.3 Decisões da Parte 6

| # | Decisão |
|---|---|
| A-56 | `profile` usa só o service de `user` e o de `progress`; `progress` e `user` não conhecem `profile` (regras no `ArchitectureTest`) |
| A-57 | `app_user.last_login_at` e índice `lower(username)` (`V5`); sem unicidade em `username`; vale o login mais recente |
| A-58 | `UserService.findByUsername` devolve `UserSummaryResponse` (com `id`), usado **só entre módulos**; nunca sai de um controller |
| A-59 | Nome fora do padrão do GitHub é 404 sem consultar o banco |
| A-60 | O DTO público do perfil é **próprio** (não reaproveita o do `progress`) e usa `String` para nível e tipo, para o `profile` não depender de `ticket` e o contrato público não mudar com DTOs internos |
| A-61 | O resumo vem de `ProgressService.getCompletedSummary`: contagens no banco (`group by`), mapas completos com zeros, tags e histórico em memória a partir de uma consulta com `join fetch` |
| A-62 | `UserWriter` passa a usar o `Clock` e `User.updateProfile` recebe o instante do login |

### 34.4 Em aberto (Parte 6)

- O total e o histórico vêm de consultas separadas; uma conclusão entre elas poderia deixá-los diferentes por um instante.
- Histórico sem paginação: avaliar quando alguém tiver muitos concluídos.
- Confirmar com `EXPLAIN`, em um banco com volume, que a busca por `username` usa o índice.

## 35. Parte 7: Conta e administração

Implementada na fase 9.

### 35.1 Exclusão de conta (RN-40)

`DELETE /api/me` com `{ "confirmUsername": "..." }`. A conta apagada é sempre a do token. O `UserService.delete` carrega o usuário, compara a confirmação com o username **atual do banco** (sem diferenciar maiúsculas), apaga o `User`, e o PostgreSQL apaga `user_ticket` e `refresh_token` em cascata (A-14). Confirmação errada: 422 `ACCOUNT_DELETION_NOT_CONFIRMED`; corpo ausente ou em branco: 400; conta inexistente: 404. O efeito sobre o cookie e sobre o access token antigo está na seção 11.

### 35.2 Mantenedores e papéis no token

```
refresh ─▶ descobre o githubId do usuário (UserService)
        ─▶ githubId está em app.admin.github-ids ?  roles = ["MAINTAINER"]  senão  roles = []
        ─▶ JWT { sub, username, roles, iss, iat, exp }
requisição ─▶ AuthenticatedUserJwtConverter: roles ─▶ autoridades ROLE_MAINTAINER
SecurityConfig: /api/admin/** ─▶ hasRole("MAINTAINER")
```

Consequência aceita: a lista só é consultada na renovação do token, então retirar alguém dela vale em até 15 minutos (a duração do access token). A integridade do claim depende do segredo do JWT: quem o vazar consegue forjar um mantenedor.

### 35.3 Decisões da Parte 7

| # | Decisão |
|---|---|
| A-63 | Exclusão de conta imediata e definitiva, confirmada pelo username do banco (422 se diferente, 400 sem corpo); a cascata é do banco |
| A-64 | `DELETE /api/me` não limpa o cookie (`user` não depende de `authentication`): o front-end chama `POST /api/auth/logout`; sem isso o `refresh` seguinte falha com 401 e limpa o cookie |
| A-65 | Uma conta excluída durante um `start` (violação da FK `user_ticket_user_id_fkey`) responde 401 `INVALID_TOKEN`, igual a uma conta inexistente |
| A-66 | Mantenedor é quem tem o `githubId` em `app.admin.github-ids` (`ADMIN_GITHUB_IDS`, vazia por padrão = ninguém) |
| A-67 | O access token ganha o claim `roles`, decidido na renovação; retirar um mantenedor vale em até 15 minutos |
| A-68 | `/api/admin/**` exige `ROLE_MAINTAINER` (401 sem token, 403 `FORBIDDEN` para usuário comum); substitui a A-42 |
| A-69 | Chamados são cadastrados por `POST /api/admin/tickets`; o `chamado.yml` não é lido automaticamente e o cadastro não consulta o GitHub |
| A-70 | A URL do template é validada por `@Pattern` (o módulo `ticket` não usa `github`); tags em `[a-z0-9-]` são criadas se não existirem |
| A-71 | `PATCH /api/admin/tickets/{id}/active` usa `activate()`/`deactivate()` na entidade e nunca apaga nada |

### 35.4 Em aberto (Parte 7)

- Verificar no cadastro, pelo GitHub, que o repositório é mesmo um template (`isTemplate`).
- Atualizar um chamado já cadastrado (título, descrição, tags) por endpoint.
- Retenção de backups do banco: decidir junto com a hospedagem (roteiro do item 10.06).
- Reautenticar (login recente) para operações destrutivas, como a exclusão de conta.

## 36. Parte 8: Entrega do backend (fase 10)

### 36.1 Documentação interativa da API (A-72)

- springdoc `springdoc-openapi-starter-webmvc-ui` **3.2.0** (a linha 3.x é a do Spring Boot 4; a 2.x não funciona nele). Fica em `/swagger-ui.html` e `/v3/api-docs`.
- Propriedade `app.docs.enabled`: `false` por padrão, `true` só no perfil `dev`. Desligada, o springdoc nem registra as rotas e o `SecurityConfig` não as libera (continuam em `denyAll`). Nunca ligar em produção.
- Cada rota declara os erros possíveis com `@ApiErrors` (enum `ApiErrorCode`, com os mesmos `code` da seção 9). O `OperationCustomizer` gera as respostas com exemplos no formato único `timestamp, status, code, message, path`. Código de erro novo entra na enum.
- Esquema de segurança `bearerAuth` (JWT), aplicado só nos controllers protegidos.

### 36.2 CORS (A-73)

- Propriedade `app.cors.allowed-origins` (variável `CORS_ALLOWED_ORIGINS`, lista separada por vírgula). **Vazia por padrão = sem CORS** (nenhum cabeçalho `Access-Control-*`).
- Com origens: valem só em `/api/**`, `allowCredentials(true)` (o cookie do refresh precisa), origens **exatas** (validadas: `scheme://host[:port]`, sem caminho e sem `*`; a aplicação não sobe com valor inválido), métodos `GET, POST, PUT, PATCH, DELETE`, cabeçalhos `Authorization` e `Content-Type`, pré-voo em cache por 1 hora. As cadeias de login e do Actuator não recebem CORS.
- **Por que o recomendado é o mesmo site:** o cookie do refresh é `SameSite=Lax`, e o navegador **não envia** esse cookie em requisição entre **sites** diferentes (domínios registráveis diferentes). Sem o cookie, o `POST /api/auth/refresh` falha. Front-end e API precisam estar no mesmo site (por exemplo, `https://dominio/` e `https://dominio/api` atrás de um proxy, ou subdomínios do mesmo domínio). O CORS só é necessário quando a origem do front-end difere da da API (por exemplo, subdomínios diferentes), e mesmo assim exige `SameSite` compatível.

### 36.3 Health e logs seguros (A-74)

- O Actuator expõe **só** `health` (`management.endpoints.web.exposure.include=health`), sem detalhes nem componentes (`show-details: never`), com as sondas `liveness` e `readiness` ligadas. O `SecurityConfig` libera `GET /actuator/health` e `GET /actuator/health/**`; qualquer outro método ou endpoint do Actuator continua negado.
- **Regra de logs:** nunca registrar token de acesso, refresh token (nem o hash), `client_secret`, cabeçalho `Authorization`, valor de cookie, corpo de requisição, query string ou senha do banco. Hoje há 6 pontos de log (`GlobalExceptionHandler`, `OAuth2LoginFailureHandler`, `ProgressService`, `GitHubClient`, `RefreshTokenService` duas vezes), e só registram caminho (sem query), id de usuário, contagens e nome de classe da exceção. Quem adicionar um log novo segue a regra; o `SafeLoggingIntegrationTest` e o `GitHubClientTest` capturam os logs (appender do Logback) com valores falsos e provam que nada disso aparece.
- Risco aceito: o `GlobalExceptionHandler` registra o stack trace da exceção inesperada, cuja mensagem vem do nosso código e das bibliotecas, nunca da requisição.

### 36.4 Perfil `prod`, imagem e Compose completo (A-75)

- **Perfil `prod`** (`SPRING_PROFILES_ACTIVE=prod`, já definido na imagem): Flyway só com `db/migration` (nada de `db/dev`, então nenhum dado de teste), `cookie-secure: true`, documentação da API desligada, `health` sem detalhes. `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` e `FRONTEND_REDIRECT_URL` vêm do ambiente **sem valor padrão**: a aplicação não sobe se faltarem. Não há nível de log definido no perfil.
- **`DB_URL` sem credencial:** a aplicação não sobe se a URL tiver `@` (`DatabaseUrlGuard`). O driver do PostgreSQL lê `usuario:senha@host` como nome do servidor e imprime a senha no erro de conexão. Usuário e senha vão em `DB_USER` e `DB_PASSWORD`.
- **Cuidado com `${VAR}` sem valor:** o Spring não falha por placeholder não resolvido, ele grava o texto `${VAR}` na propriedade. Por isso `app.frontend.redirect-url` agora exige uma URL `http(s)` (`@Pattern`), e o `jwt-secret` já exige Base64 de pelo menos 32 bytes. Variável nova e obrigatória precisa de uma validação que rejeite o texto literal.
- **Imagem** (`Dockerfile`, vários estágios): build com JDK 25 e Maven Wrapper (`package -DskipTests`; os testes rodam no CI), execução com JRE 25, usuário **não root** (`app`, uid 10001), `curl` instalado só para o healthcheck. O `.dockerignore` exclui `.env*`, `.git`, `target`, `.claude`, `.idea`, `http` (arquivos locais com token), `docs` e outros. A imagem não contém `.env` nem segredo; só `SPRING_PROFILES_ACTIVE=prod` no ambiente.
- **Compose:** `docker compose up -d` continua subindo só o banco. `docker compose --profile full up --build` sobe também o `app` (espera o banco ficar saudável, healthcheck em `/actuator/health`). O `app` monta o próprio `DB_URL` apontando para o serviço `db`, e recebe os demais valores do `.env` por `${VAR}`.
- **Atrás de um proxy que termina o TLS**, o perfil `prod` já usa `server.forward-headers-strategy=framework` (seção 36.5) para o Spring enxergar `https` (o `redirect_uri` do OAuth depende disso). Só ative com o proxy na frente, nunca com a porta exposta direto, porque os cabeçalhos `X-Forwarded-*` podem ser forjados.

### 36.5 Hospedagem no Railway (A-76)

- **Decisão (2026-12-29):** API e PostgreSQL no Railway (plano Hobby); front-end na Vercel, depois. O Railway constrói o `Dockerfile` da raiz direto do GitHub (deploy da `main`, com "Wait for CI" ligado, então só vai ao ar o que passou no CI). **Não há workflow de deploy, nem GHCR, nem token ou secret do Railway no GitHub**: o repositório não guarda nenhuma credencial de implantação.
- **Perfil `prod`:** `server.port: ${PORT:8080}` (o Railway define `PORT`); `server.forward-headers-strategy: framework`, porque o proxy do Railway termina o TLS e sem isso o `redirect_uri` do OAuth sairia `http` (testado nos dois sentidos). Por isso a API **nunca** deve ficar acessível direto, só pelo domínio do Railway. Pool Hikari com no máximo 5 conexões (1 ociosa).
- **Banco pela rede privada:** `DB_URL`, `DB_USER` e `DB_PASSWORD` são montados no painel com referências ao serviço Postgres (rede privada interna, sem TCP proxy público). Nenhum valor tem padrão no perfil.
- **Custo:** heap limitado por `JAVA_OPTS` no `Dockerfile` (`-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError`; medido: com 512 MiB a imagem sobe usando cerca de 300 MiB). App Sleeping ligado, alerta de gasto US$ 5, limite rígido US$ 10, Agent em 0, e desligamento depois de cerca de 5 dias.
- **App Sleeping:** o primeiro acesso depois de um período parado pode demorar cerca de 1 minuto e a primeira resposta pode ser um erro 502; o front-end deve tentar de novo. O Railway só põe para dormir um serviço sem tráfego de saída, e tráfego pela rede privada (inclusive consultas ao banco) conta como saída. A rotina diária de limpeza de refresh tokens (03:00 UTC) acorda o serviço uma vez por dia.
- **Backup:** não há backup automático; ver RN-40 no `docs/03`.

### 36.6 Em aberto (Parte 8)

- **Passos manuais no Railway** (item 10.06, do Breno): criar o projeto, o domínio, o OAuth App de produção e as variáveis, conforme o roteiro. O front-end na Vercel e o domínio definitivo ficam para depois; até lá `FRONTEND_REDIRECT_URL` é provisório.
- **Limite de requisições por usuário** em `complete`, `PUT solution` e `ci/refresh`, que consultam o GitHub (hoje só o `ci/refresh` tem intervalo mínimo, RN-41).
- Verificar no cadastro de chamados, pelo GitHub, que o repositório é um template (seção 35.4).
- Reautenticar para operações destrutivas, como a exclusão de conta (seção 35.4).
- Tag `backend-mvp`: criada pelo Breno depois do merge da fase 10 na `main`.

## Histórico

| Data | Alteração |
|---|---|
| 2026-12-08 | Parte 1: estilo e organização do código |
| 2026-12-08 | Código em inglês (A-07) e banco PostgreSQL (A-08) |
| 2026-12-08 | Parte 2: endpoints da API (seções 7 a 13) |
| 2026-12-08 | Parte 3: fluxo do login com GitHub (rascunho com sessão em cookie) |
| 2026-12-09 | Parte 3 reescrita: JWT + refresh token no lugar da sessão (A-18 a A-25). Ajustes nas seções 2, 7.3, 9, 11 e 13 |
| 2026-12-09 | Parte 4: integração com a API do GitHub (seções 23 a 31). Endpoint de atualização do selo, código 429 e ajustes de front-end |
| 2026-12-28 | Parte 3 implementada (módulo `authentication`): propriedades, peças no Spring, duas cadeias de segurança, rotas, decisões A-37 a A-45 e seção 22 atualizada. FK de `refresh_token` aponta para `app_user` |
| 2026-12-26 | Módulo `github` implementado: pacotes `config` e `exception`, campo `isTemplate`, propriedade `github.api.workflow-file`, tradução de respostas (A-35, A-36) e validação com a API real (seção 32) |
| 2026-12-28 | Parte 5 implementada (módulo `progress`, fase 7): `UserTicketWriter`, rotas de `/api/me/tickets`, decisões A-46 a A-55, código `TICKET_CONCURRENT_UPDATE` e correção da seção 28 (o refresh faz duas chamadas ao GitHub) |
| 2026-12-28 | Parte 6 implementada (módulo `profile`, fase 8): perfil público, `last_login_at` e índice `lower(username)` (`V5`), decisões A-56 a A-62 e diagrama da seção 3 atualizado |
| 2026-12-28 | Parte 7 (fase 9): exclusão de conta, mantenedores e endpoints de administração; decisões A-63 a A-71; A-42 substituída; seções 7.2, 7.4, 9, 11, 13, 18 e 22 atualizadas |
| 2026-12-29 | Parte 8 (fase 10): documentação da API (A-72) e CORS (A-73), seção 36 |
| 2026-12-29 | Health e logs seguros (fase 10): seção 36.3 e A-74 |
| 2026-12-29 | Perfil `prod`, imagem Docker e Compose completo (fase 10): seção 36.4 e A-75; `redirect-url` passa a exigir URL http(s) |
| 2026-12-29 | Entrega do backend (fase 10): pendências na seção 36.6 e conferência regra → teste |
| 2026-12-29 | Hospedagem no Railway (fase 10): seção 36.5 e A-76; perfil `prod` com `PORT`, forward headers, pool e heap |
