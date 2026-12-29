# Chama o Dev: Modelo de Domínio

> Documento 04. Define as entidades, seus campos, relacionamentos e as regras que cada entidade protege.
> Este documento descreve o **domínio**, e não o código. Nomes de colunas, índices e endpoints entram na fase de arquitetura.
> **Nomenclatura:** os documentos falam do domínio em português (chamado, usuário), mas o **código usa inglês** (decisão M-08). A tabela da seção 2 faz a ponte entre os dois.

## 1. Visão geral

```mermaid
erDiagram
    USER ||--o{ USER_TICKET : "has"
    TICKET ||--o{ USER_TICKET : "taken by"
    TICKET }o--o{ TAG : "classified by"

    USER {
        long id PK
        long githubId UK
        string username
        string name
        string avatarUrl
        instant createdAt
        instant lastLoginAt
    }
    TICKET {
        long id PK
        string title
        string shortDescription
        TicketType type
        Difficulty difficulty
        string templateRepositoryUrl
        boolean active
        instant createdAt
    }
    TAG {
        long id PK
        string name UK
    }
    USER_TICKET {
        long id PK
        TicketStatus status
        instant startedAt
        instant completedAt
        string solutionUrl
        CiStatus ciStatus
        instant ciCheckedAt
    }
```

Quatro entidades e quatro enums. A tabela técnica `refresh_token` (login) não faz parte do domínio e está descrita no documento 05, seção 15. O chamado (`Ticket`) é **global**, o mesmo para todos, e o estado de cada usuário vive em `UserTicket`.

## 2. Glossário: domínio (português) e código (inglês)

| Termo do domínio | Código | Valores / observação |
|---|---|---|
| Usuário | `User` | |
| Chamado | `Ticket` | |
| Usuário-chamado | `UserTicket` | Relação que guarda o estado |
| Tag | `Tag` | |
| Tipo | `TicketType` | `FEATURE`, `BUG` |
| Nível | `Difficulty` | `FACIL` → `EASY`, `MEDIO` → `MEDIUM`, `DIFICIL` → `HARD` |
| Status do chamado | `TicketStatus` | `EM_ANDAMENTO` → `IN_PROGRESS`, `CONCLUIDO` → `COMPLETED` |
| Disponível | `AVAILABLE` | **Nunca persistido**, só aparece em DTOs calculados (RN-12) |
| Selo de CI | `CiStatus` | `PASSANDO` → `PASSING`, `FALHANDO` → `FAILING`, `INDISPONIVEL` → `UNAVAILABLE` |

Os documentos 01, 02 e 03 continuam usando os termos em português. Sempre que um deles citar `FACIL`, `EM_ANDAMENTO`, `UsuarioChamado` e semelhantes, o equivalente no código está nesta tabela. O arquivo `chamado.yml` dos repositórios continua em português, pois é conteúdo escrito por pessoas, e quem o lê traduz os valores para os enums.

## 3. Entidades

### 3.1 User (Usuário)

Pessoa autenticada via GitHub (RN-01 a RN-04).

| Campo | Tipo | Regras |
|---|---|---|
| `id` | Long | Identificador interno |
| `githubId` | Long | Obrigatório, **único**, nunca muda (RN-02) |
| `username` | String | Obrigatório. Atualizado a cada login (RN-02) |
| `name` | String | Opcional (o GitHub permite perfil sem nome) |
| `avatarUrl` | String | Opcional. Atualizado a cada login |
| `createdAt` | Instant | Definido no primeiro login (RN-03) |
| `lastLoginAt` | Instant | Atualizado a cada login; desempata dois usuários com o mesmo `username` (o mais recente vale) |

Não há campo de e-mail (RN-04).

### 3.2 Ticket (Chamado)

Uma atividade do catálogo. Os dados vêm do `chamado.yml` do repositório (RN-36).

| Campo | Tipo | Regras |
|---|---|---|
| `id` | Long | **Não é gerado pelo banco.** Vem do `id` do `chamado.yml`, para que o chamado 1 do repositório seja o chamado 1 da plataforma |
| `title` | String | Obrigatório |
| `shortDescription` | String | Obrigatório, exibida na listagem (RN-08) |
| `type` | TicketType | Obrigatório |
| `difficulty` | Difficulty | Obrigatório |
| `templateRepositoryUrl` | String | Obrigatório. Base da validação de RN-22 |
| `active` | boolean | `true` por padrão. Chamados com participação não são excluídos, apenas desativados (RN-11) |
| `createdAt` | Instant | Data de cadastro na plataforma |
| `tags` | Set&lt;Tag&gt; | Zero ou mais tags de conceito |

### 3.3 Tag

Conceito praticado em um chamado (ex.: `jpa`, `validacao`, `excecoes`, `testes`).

| Campo | Tipo | Regras |
|---|---|---|
| `id` | Long | Identificador interno |
| `name` | String | Obrigatório, **único**, em minúsculas |

A lista inicial de tags está no documento 02, seção 12.

### 3.4 UserTicket (Usuário-chamado)

A relação entre um usuário e um chamado que ele **iniciou**. É onde mora o estado (RN-12 a RN-18).

| Campo | Tipo | Regras |
|---|---|---|
| `id` | Long | Identificador interno |
| `user` | User | Obrigatório |
| `ticket` | Ticket | Obrigatório |
| `status` | TicketStatus | `IN_PROGRESS` ou `COMPLETED` |
| `startedAt` | Instant | Obrigatório. Definido ao iniciar e **nunca muda** (RN-25) |
| `completedAt` | Instant | Nulo enquanto em andamento. Atualizado a cada edição do link (RN-25) |
| `solutionUrl` | String | Nulo enquanto em andamento. Segue RN-20 a RN-22 |
| `ciStatus` | CiStatus | Nulo enquanto em andamento |
| `ciCheckedAt` | Instant | Nulo enquanto em andamento (RN-29) |

**Restrição de unicidade:** o par (`user`, `ticket`) é único (RN-13).

## 4. Estados e transições

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE: chamado ativo
    AVAILABLE --> IN_PROGRESS: start (RN-14)
    IN_PROGRESS --> COMPLETED: complete com link válido (RN-16, RN-19)
    COMPLETED --> COMPLETED: updateSolution (RN-25)
    COMPLETED --> [*]
```

`AVAILABLE` aparece no diagrama, mas **não é gravado**: ele significa "não existe registro de `UserTicket`". Para a API, a resposta da listagem pode usar um estado calculado que inclui `AVAILABLE`, mas ele nunca é persistido.

## 5. Invariantes de UserTicket

A entidade deve se proteger para nunca ficar em um estado inválido.

| Status | `startedAt` | `completedAt` | `solutionUrl` | `ciStatus` |
|---|---|---|---|---|
| `IN_PROGRESS` | preenchido | nulo | nulo | nulo |
| `COMPLETED` | preenchido | preenchido | preenchido | preenchido (mesmo que `UNAVAILABLE`) |

Além disso, em `COMPLETED` vale sempre `completedAt >= startedAt`.

## 6. Dados derivados (não são armazenados)

Estes valores são calculados a partir dos registros existentes, nunca gravados em colunas próprias:

| Dado | Como é calculado |
|---|---|
| Tempo entre iniciar e concluir | `completedAt - startedAt` (RN-32) |
| Total de concluídos | Contagem de `UserTicket` com `status = COMPLETED` do usuário (RN-31) |
| Concluídos por nível e por tipo | Agrupamento sobre os chamados concluídos (RN-31) |
| Tags praticadas | União das tags dos chamados concluídos (RN-31) |
| Estado de um chamado para um usuário | Ausência de registro = `AVAILABLE`; senão, o `status` gravado (RN-12) |

Guardar contadores prontos seria mais rápido de ler, mas criaria o risco de ficarem inconsistentes com o histórico. No MVP, a contagem calculada na hora é suficiente.

## 7. Onde cada regra é protegida

| Regra | Protegida por |
|---|---|
| RN-02 (`githubId` único e imutável) | Restrição de unicidade no banco + entidade sem setter para `githubId` |
| RN-13 (um registro por usuário e chamado) | Restrição de unicidade no banco |
| RN-14, RN-16, RN-17, RN-25 (transições de estado) | Métodos da entidade `UserTicket` (`start`, `complete`, `updateSolution`) e camada de serviço |
| Invariantes da seção 5 | Métodos da entidade (a entidade não permite estado inválido) |
| RN-09, RN-10 (filtro da listagem) | Consulta no repositório |
| RN-20 a RN-22 (validação do link) | Serviço, consultando a API do GitHub |
| RN-11 (desativar, não excluir) | Campo `active` + serviço de administração |

## 8. Decisões deste documento

| # | Decisão |
|---|---|
| M-01 | `Ticket.id` vem do `chamado.yml`, e não é gerado pelo banco |
| M-02 | `AVAILABLE` não existe no enum persistido |
| M-03 | Estatísticas do perfil são calculadas, não armazenadas |
| M-04 | Datas e horas usam `Instant` (UTC, RN-39) |
| M-05 | Enums são gravados como texto (`STRING`), nunca como número |
| M-06 | Exclusão de conta apaga o `User` e todos os seus `UserTicket` definitivamente (RN-40) |
| M-07 | Não se guarda a data da primeira conclusão: só vale a data atual de `completedAt` (RN-25) |
| M-08 | Todo o código (classes, campos, enums, pacotes) usa **inglês**. Os documentos seguem em português, com a tabela da seção 2 como ponte |

## 9. Em aberto

- Revisão da lista de tags após o piloto (lista inicial no documento 02, seção 12).
- Retenção de backups do banco (RN-40): o fluxo da exclusão está definido (imediata, definitiva, confirmada pelo username; `docs/05`, seção 35.1), mas por quanto tempo os backups guardam os dados de uma conta já excluída ainda precisa ser decidido junto com a hospedagem.
- Se `Ticket` é o melhor nome em inglês para "chamado" (alternativas: `Task`, `Issue`).

## Histórico

| Data | Alteração |
|---|---|
| 2026-12-08 | Versão inicial |
| 2026-12-08 | Decisões M-06 e M-07 (exclusão de conta apaga tudo; sem data da primeira conclusão) |
| 2026-12-08 | Nomes do código em inglês (M-08) e glossário domínio/código |
| 2026-12-29 | `lastLoginAt` no `User` (usado para desempatar nomes de usuário repetidos, fase 8) e exclusão de conta deixa de ser fluxo em aberto; resta a retenção de backups |
