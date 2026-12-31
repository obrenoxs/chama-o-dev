<p align="center">
  <img src="docs/identidade/banner.png" alt="Chama o Dev: tem um chamado aberto. Chama o Dev." width="100%">
</p>

<p align="center">
  <img alt="Status" src="https://img.shields.io/badge/status-em%20desenvolvimento-FF7A1A?style=flat-square">
  <a href="https://github.com/obrenoxs/chama-o-dev/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/obrenoxs/chama-o-dev/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Java" src="https://img.shields.io/badge/Java-25-1B1A2E?style=flat-square&logo=openjdk&logoColor=white">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-backend-6DB33F?style=flat-square&logo=springboot&logoColor=white">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-banco-4169E1?style=flat-square&logo=postgresql&logoColor=white">
  <img alt="Licença" src="https://img.shields.io/badge/licen%C3%A7a-MIT-F6EFE3?style=flat-square&labelColor=1B1A2E">
</p>

# Chama o Dev

Plataforma para quem está começando e quer **praticar o dia a dia real de desenvolvimento** antes da primeira vaga. Em vez de exercícios isolados de algoritmo, cada atividade é um **chamado**: um repositório completo de uma empresa fictícia, com ticket, critérios de aceite e testes.

Você entende um código que não escreveu, lê a documentação, corrige um bug ou implementa uma feature sem quebrar o que já existe, e entrega o link da sua solução. Cada chamado concluído aparece no seu perfil público.

> **Status:** o **backend do MVP está pronto** (fases 0 a 10): login com GitHub, catálogo, progresso, perfil público, exclusão de conta, administração de chamados, documentação da API e imagem Docker. A hospedagem está decidida (backend e banco no Railway; ver [Publicação](#publicação-no-railway)); as **telas do front-end estão prontas** (com testes fim a fim e a configuração da Vercel; falta publicar). Os 9 chamados do piloto estão publicados; falta cadastrá-los no ambiente publicado. A documentação, o modelo de domínio, a arquitetura e o design das telas estão em [`docs/`](docs/).

## Sumário

- [O problema](#o-problema)
- [Como funciona](#como-funciona)
- [Funcionalidades do MVP](#funcionalidades-do-mvp)
- [Telas](#telas)
- [Tecnologias](#tecnologias)
- [Arquitetura](#arquitetura)
- [Modelo de dados](#modelo-de-dados)
- [API](#api)
- [Regras importantes](#regras-importantes)
- [Como rodar](#como-rodar)
- [Estrutura do repositório](#estrutura-do-repositório)
- [Documentação](#documentação)
- [Roadmap](#roadmap)
- [Autor](#autor)

## O problema

Quem aprende a programar costuma fazer cursos e projetos próprios, mas quase nunca encontra o que o trabalho exige: entender um sistema que já existe, seguir um ticket, respeitar testes e padrões de um time, resolver um bug sem causar outro. É difícil entrar no mercado sem ter treinado isso.

O Chama o Dev oferece esse treino de forma realista e acessível, com a plataforma cuidando do catálogo, do acompanhamento do progresso e do histórico público.

## Como funciona

```mermaid
flowchart LR
    A[Escolhe um chamado<br/>no catálogo] --> B[Inicia o chamado]
    B --> C[Cria a cópia do repositório<br/>a partir do template]
    C --> D[Lê o ticket e resolve<br/>BUG ou FEATURE]
    D --> E[Entrega o link<br/>da sua solução]
    E --> F[Chamado concluído<br/>com selo de CI no perfil]
```

1. **Escolha** um chamado por nível (fácil, médio ou difícil) e por tipo (bug ou feature).
2. **Resolva** no seu próprio repositório, criado a partir do template do chamado, seguindo o ticket e fazendo os testes passarem.
3. **Entregue** o link da solução. A plataforma confere se o repositório é público e veio do template, e mostra um selo com o resultado dos testes (CI).

### Estados de um chamado para cada usuário

```mermaid
stateDiagram-v2
    [*] --> Disponivel
    Disponivel --> EmAndamento: iniciar
    EmAndamento --> Concluido: entregar solução
    Concluido --> Concluido: editar link ou atualizar selo
    note right of Disponivel
      Estado implícito:
      não existe registro no banco
    end note
```

## Funcionalidades do MVP

- Login com GitHub, sem e-mail e sem senha.
- Catálogo público de chamados, com filtro por nível e por tipo e paginação.
- Detalhe do chamado e acompanhamento do progresso: iniciar, entregar a solução, editar o link.
- Selo de CI (passando, falhando ou indisponível) lido do GitHub Actions da solução.
- Perfil público com chamados concluídos, conceitos praticados e link para o GitHub.
- Exclusão de conta, com remoção dos dados (LGPD).
- Administração: mantenedores cadastram e desativam chamados por endpoint próprio.

Fora do MVP: busca por tag, chamados em outras linguagens e modo escuro.

## Telas

O protótipo das telas está em [`docs/telas/`](docs/telas/), seguindo o [design padrão](docs/07-design-padrao.md).

| Home | Catálogo |
| :---: | :---: |
| <img src="docs/telas/01-home.png" alt="Home" width="420"> | <img src="docs/telas/02-catalogo.png" alt="Catálogo de chamados" width="420"> |

| Detalhe: disponível | Detalhe: em andamento |
| :---: | :---: |
| <img src="docs/telas/03-detalhe-disponivel.png" alt="Detalhe do chamado disponível" width="420"> | <img src="docs/telas/04-detalhe-em-andamento.png" alt="Detalhe do chamado em andamento" width="420"> |

| Detalhe: concluído | Meus chamados |
| :---: | :---: |
| <img src="docs/telas/05-detalhe-concluido.png" alt="Detalhe do chamado concluído" width="420"> | <img src="docs/telas/06-meus-chamados.png" alt="Meus chamados" width="420"> |

| Perfil público | Como funciona |
| :---: | :---: |
| <img src="docs/telas/07-perfil-publico.png" alt="Perfil público" width="420"> | <img src="docs/telas/14-como-funciona.png" alt="Como funciona" width="420"> |

<details>
<summary>Erros e estados vazios</summary>

| | |
| :---: | :---: |
| <img src="docs/telas/08-erro-404.png" alt="Página não encontrada" width="420"> | <img src="docs/telas/09-sessao-expirada.png" alt="Sessão expirada" width="420"> |
| <img src="docs/telas/10-meus-chamados-vazio.png" alt="Meus chamados vazio" width="420"> | <img src="docs/telas/11-catalogo-sem-resultados.png" alt="Catálogo sem resultados" width="420"> |
| <img src="docs/telas/12-erro-link-solucao.png" alt="Erro no link da solução" width="420"> | <img src="docs/telas/13-github-indisponivel.png" alt="GitHub indisponível" width="420"> |
| <img src="docs/telas/15-excluir-conta.png" alt="Excluir conta" width="420"> | |

</details>

## Tecnologias

| Camada | Tecnologia |
| --- | --- |
| Linguagem | Java 25 (LTS) |
| Framework | Spring Boot 4 (Web, Security, Data JPA, Validation, Actuator) e springdoc (documentação interativa, só em `dev`) |
| Banco de dados | PostgreSQL, com migrações Flyway |
| Autenticação | Login OAuth2 com GitHub, JWT de acesso (15 min) e refresh token rotativo |
| Integração | API REST do GitHub, via `RestClient` |
| Testes | JUnit, MockMvc, Testcontainers, ArchUnit (Mockito nos testes de service) e JaCoCo (cobertura) |
| Build e CI | Maven (wrapper `./mvnw`), GitHub Actions e imagem Docker em vários estágios |
| Front-end | React, TypeScript, Vite, React Router, TanStack Query e Tailwind CSS; testes com Vitest, Testing Library e MSW; Playwright para capturas de tela |
| Hospedagem | Front-end na Vercel e backend no Railway |

Os chamados em si são repositórios separados, em Java 25 com Spring Boot e H2, seguindo o [Padrão de Chamado](docs/02-padrao-de-chamado.md).

## Arquitetura

Monólito modular, com pacotes organizados por módulo e, dentro de cada módulo, por camadas (`controller`, `service`, `repository`, `dto`). Os módulos conversam por serviços, nunca por repositórios, e as dependências não formam ciclos (conferido por testes de arquitetura).

```mermaid
flowchart TD
    authentication --> user
    progress --> user
    progress --> ticket
    progress --> github
    profile --> user
    profile --> progress
    shared[shared: erros, segurança, utilidades]
```

| Módulo | Responsabilidade |
| --- | --- |
| `user` | Usuário da plataforma, cadastro no primeiro login e exclusão de conta |
| `ticket` | Catálogo público de chamados, níveis, tipos e tags, e cadastro/desativação por mantenedores |
| `progress` | Iniciar, entregar, editar a solução e atualizar o selo de CI |
| `profile` | Perfil público, montado a partir de `user` e `progress` |
| `authentication` | Login com GitHub, JWT, refresh token e papel de mantenedor |
| `github` | Cliente da API do GitHub, que devolve só fatos crus |
| `shared` | Tratamento de erros, configuração de segurança e utilidades |

Pacote base: `io.github.obrenoxs.chamaodev`. Detalhes em [`docs/05-arquitetura.md`](docs/05-arquitetura.md).

## Modelo de dados

```mermaid
erDiagram
    APP_USER ||--o{ USER_TICKET : "progride em"
    TICKET ||--o{ USER_TICKET : "é feito por"
    TICKET }o--o{ TAG : "tem"
    APP_USER ||--o{ REFRESH_TOKEN : "possui"

    APP_USER {
        bigint id PK
        bigint github_id UK
        string username
        string name
        string avatar_url
        timestamptz created_at
        timestamptz last_login_at
    }
    TICKET {
        int id PK
        string title
        string short_description
        string type
        string difficulty
        string template_repository_url
        boolean active
    }
    USER_TICKET {
        bigint user_id FK
        int ticket_id FK
        string status
        timestamptz started_at
        timestamptz completed_at
        string solution_url
        string ci_status
        timestamptz ci_checked_at
        bigint version
    }
    TAG {
        int id PK
        string name UK
    }
    REFRESH_TOKEN {
        bigint id PK
        bigint user_id FK
        string token_hash UK
        timestamptz expires_at
        timestamptz revoked_at
    }
```

Mais em [`docs/04-modelo-de-dominio.md`](docs/04-modelo-de-dominio.md).

## API

| Método e rota | Acesso | Descrição |
| --- | --- | --- |
| `GET /api/tickets` | Público | Lista chamados por nível (obrigatório) e tipo, paginada |
| `GET /api/tickets/{id}` | Público | Detalhe de um chamado |
| `GET /api/profiles/{username}` | Público | Perfil público |
| `GET /oauth2/authorization/github` | Público | Inicia o login com GitHub |
| `POST /api/auth/refresh` | Cookie | Renova o token de acesso |
| `POST /api/auth/logout` | Cookie | Encerra a sessão |
| `GET /api/me` | Logado | Dados do usuário atual |
| `GET /api/me/tickets/available` | Logado | Chamados disponíveis para o usuário |
| `GET /api/me/tickets?status=` | Logado | Chamados em andamento ou concluídos |
| `POST /api/me/tickets/{id}/start` | Logado | Inicia um chamado |
| `POST /api/me/tickets/{id}/complete` | Logado | Entrega a solução |
| `PUT /api/me/tickets/{id}/solution` | Logado | Edita o link da solução |
| `POST /api/me/tickets/{id}/ci/refresh` | Logado | Atualiza o selo de CI (no máximo 1 vez por minuto) |
| `DELETE /api/me` | Logado | Exclui a conta e os dados (corpo: `confirmUsername`) |
| `POST /api/admin/tickets` | Mantenedor | Cadastra um chamado (`id` repetido dá 409) |
| `PATCH /api/admin/tickets/{id}/active` | Mantenedor | Ativa ou desativa um chamado (nunca apaga) |
| `GET /actuator/health` (e `/liveness`, `/readiness`) | Público | Saúde da aplicação, sem detalhes |

Erros seguem um formato único (`timestamp`, `status`, `code`, `message`, `path`). A lista completa de códigos está no documento de arquitetura. Em `dev`, a documentação interativa (Swagger UI) fica em `http://localhost:8080/swagger-ui.html`; em produção ela não existe.

## Regras importantes

- O link da solução precisa ser de um repositório **público** criado a partir do template do chamado. Não exigimos que o dono seja o usuário.
- O selo de CI é **só informativo**: nunca bloqueia a conclusão.
- O usuário pode editar o link; a data de conclusão passa a ser a da edição.
- A plataforma nunca chama o GitHub dentro de uma transação de banco.
- Datas são guardadas em UTC.
- Excluir a conta é imediato e definitivo, e exige digitar o nome de usuário; remove o usuário, o progresso e os tokens.
- Mantenedor é quem tem o `githubId` em `ADMIN_GITHUB_IDS`. O papel vai no token de acesso, então uma mudança vale em até 15 minutos.
- Nenhum log registra token, cookie, cabeçalho `Authorization`, segredo ou corpo de requisição (há teste que prova).

Todas as regras estão em [`docs/03-regras-de-negocio.md`](docs/03-regras-de-negocio.md).

## Como rodar

Pré-requisitos: **Java 25** e **Docker** com Docker Compose.

### Dia a dia: só o banco no Docker, a API no Maven

```bash
git clone https://github.com/obrenoxs/chama-o-dev.git
cd chama-o-dev
cp .env.example .env      # preencha os valores (tabela abaixo)
docker compose up -d      # PostgreSQL em localhost:5432
./mvnw spring-boot:run    # API em http://localhost:8080 (perfil dev)
```

### Front-end

Pré-requisito: **Node.js** na versão de [`frontend/.nvmrc`](frontend/.nvmrc).

```bash
npm --prefix frontend ci
npm --prefix frontend run dev        # http://localhost:5173, usando a API em localhost:8080
npm --prefix frontend run dev:mock   # o mesmo, com a API simulada (sem back-end)
npm --prefix frontend run verify     # lint, tipos, testes, build e os 2 testes de fumaça no navegador
```

Em `dev`, a página http://localhost:5173/dev/ui mostra os componentes de interface. O `verify` e a captura de telas (`npm --prefix frontend run screenshot`) precisam antes do navegador do Playwright: `npx playwright install chromium`, dentro de `frontend/`.

### Tudo no Docker (imagem da aplicação + banco)

```bash
docker compose --profile full up --build   # API em http://localhost:8080 (perfil prod)
```

Essa forma usa o perfil `prod`: sem dados de teste, sem documentação interativa, cookie `Secure`. Ela **exige** `JWT_SECRET` e `FRONTEND_REDIRECT_URL` (sem eles a aplicação não sobe). Como o cookie é `Secure`, ele foi pensado para HTTPS (atrás de um proxy); em HTTP puro o navegador pode não guardá-lo. Para desenvolver, prefira a forma anterior.

### Perfis

| Perfil | Quando | O que muda |
| --- | --- | --- |
| `dev` (padrão) | Máquina local | Lê o `.env`, carrega os 9 chamados do piloto e um inativo de teste (`db/dev`), cookie sem `Secure`, documentação interativa ligada |
| `prod` | Imagem Docker e hospedagem | Sem dados de teste, cookie `Secure`, documentação desligada, tudo vindo do ambiente, porta por `PORT`, cabeçalhos do proxy (`X-Forwarded-*`) respeitados, pool de banco pequeno |
| `test` | `./mvnw verify` | Banco descartável (Testcontainers) e valores falsos |

### Variáveis de ambiente

| Variável | Para que serve | Obrigatória em `prod` |
| --- | --- | --- |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Banco e credenciais do PostgreSQL | Sim |
| `DB_URL` | URL JDBC, por exemplo `jdbc:postgresql://localhost:5432/chamaodev` (o Compose completo monta a sua) | Sim |
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | OAuth App do GitHub, para o login (em produção, um OAuth App **separado** do de desenvolvimento) | Sim |
| `JWT_SECRET` | Chave de assinatura do token de acesso (Base64 de pelo menos 32 bytes, por exemplo `openssl rand -base64 48`) | Sim |
| `FRONTEND_REDIRECT_URL` | URL do front-end para onde o login redireciona (`https://dominio/auth/callback`) | Sim |
| `GITHUB_API_TOKEN` | Token fine-grained somente leitura de repositórios públicos, para ampliar o limite da API do GitHub | Não (limite menor) |
| `ADMIN_GITHUB_IDS` | `githubId` dos mantenedores, separados por vírgula (vazio = ninguém) | Não |
| `CORS_ALLOWED_ORIGINS` | Origens do front-end, só se ele ficar em **outro** site (vazio = sem CORS) | Não |
| `PORT` | Porta HTTP (o Railway define; padrão 8080) | Não |
| `JAVA_OPTS` | Opções da JVM (a imagem já limita o heap com `-XX:MaxRAMPercentage=60`) | Não |

O `.env` está no `.gitignore` e **nunca** vai para o Git. Se um segredo for exposto, revogue e gere outro.

### Front-end e API no mesmo site (CORS)

O recomendado é servir o front-end e a API sob o **mesmo site** (por exemplo `https://dominio/` e `https://dominio/api`, atrás de um proxy). O cookie do refresh token é `SameSite=Lax`, e o navegador **não o envia** em requisições entre sites diferentes; sem ele, a renovação do token falha. Por isso o CORS vem **desligado** (`CORS_ALLOWED_ORIGINS` vazia). Se for preciso, informe as origens exatas (sem `*`); a API então aceita credenciais só delas.

### Publicação no Railway

A API e o PostgreSQL ficam no Railway (plano Hobby); o front-end, na Vercel, depois. O Railway constrói o `Dockerfile` da raiz direto do GitHub a cada push na `main`, esperando o CI ficar verde ("Wait for CI"). **O repositório não guarda nenhuma credencial de deploy** (sem token nem secret do Railway no GitHub); os segredos de produção vivem só no painel de variáveis do Railway. O banco é acessado pela rede privada do projeto, sem acesso público.

Pontos de atenção:

- **App Sleeping:** o serviço dorme sem tráfego; o primeiro acesso depois disso pode levar cerca de 1 minuto (e a primeira resposta pode ser um erro 502).
- **Sem backup automático:** antes de desligar, `pg_dump` manual (ver RN-40 no [`docs/03`](docs/03-regras-de-negocio.md)).
- **Mesmo site:** a API em `*.up.railway.app` e o front-end em `*.vercel.app` são sites diferentes, e o cookie do refresh não iria entre eles. Por isso a Vercel repassa `/api`, `/oauth2` e `/login` para a API ([`frontend/vercel.json`](frontend/vercel.json)), e o navegador fala só com um domínio. Variáveis no Railway: `FRONTEND_REDIRECT_URL` e `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_REDIRECTURI`, ambas com o domínio da Vercel ([`docs/08`](docs/08-arquitetura-front-end.md), seção 9).
- **Zero dados de teste em produção:** o catálogo começa vazio; os chamados entram por `POST /api/admin/tickets`.

### Testes

```bash
./mvnw verify
```

Rodam os testes de regras de negócio, de segurança, as regras de arquitetura (ArchUnit) e os de integração. Estes últimos usam o Testcontainers, que cria um PostgreSQL descartável: o Docker precisa estar ligado, e o `.env` não é usado (perfil `test`). O relatório de cobertura (JaCoCo) sai em `target/site/jacoco/index.html`, e o build falha se a cobertura de linhas de `progress.service` ou `authentication.service` cair abaixo de 95%.

### Comandos úteis

| Comando | O que faz |
| --- | --- |
| `docker compose ps` | Mostra o estado do banco (deve estar `healthy`) |
| `docker compose down` | Para o banco e mantém os dados |
| `docker compose down -v` | Para o banco e **apaga** os dados |

Se a porta 5432 já estiver ocupada, troque o mapeamento em `docker-compose.yml` (por exemplo `5433:5432`) e ajuste a porta no `DB_URL`.

## Estrutura do repositório

```
chama-o-dev/
├── .github/workflows/   CI do back-end e do front-end a cada push e pull request na main
├── docs/                documentação, telas e identidade visual
├── src/main/java/...    código, organizado por módulo e camadas
├── src/test/java/...    testes
├── frontend/            front-end em React (documento 08)
├── Dockerfile           imagem da aplicação (vários estágios, usuário não root)
├── docker-compose.yml   PostgreSQL (padrão) e aplicação completa (profile `full`)
└── .env.example         modelo das variáveis (sem valores)
```

## Documentação

Tudo o que define o projeto está em [`docs/`](docs/).

| Documento | Conteúdo |
| --- | --- |
| [01. Visão e escopo](docs/01-visao-e-escopo.md) | Propósito, escopo do MVP e decisões |
| [02. Padrão de chamado](docs/02-padrao-de-chamado.md) | Como é um repositório de chamado |
| [03. Regras de negócio](docs/03-regras-de-negocio.md) | RN-01 a RN-41 |
| [04. Modelo de domínio](docs/04-modelo-de-dominio.md) | Entidades, estados e invariantes |
| [05. Arquitetura](docs/05-arquitetura.md) | Módulos, endpoints, JWT e integração com o GitHub |
| [06. Identidade visual](docs/06-identidade-visual.md) | Logo, paleta e tipografia |
| [07. Design padrão](docs/07-design-padrao.md) | Regras visuais e telas aprovadas |
| [08. Arquitetura do front-end](docs/08-arquitetura-front-end.md) | Organização do front, sessão, rotas e contrato com a API |

## Roadmap

- [x] Documentação, regras de negócio, modelo de domínio e arquitetura
- [x] Identidade visual e design das telas
- [x] Fundação do backend (banco com Flyway, tratamento de erros, testes de arquitetura e CI)
- [x] Módulos `user`, `ticket`, `github`, `authentication`, `progress` e `profile`
- [x] Exclusão de conta, administração de chamados, documentação da API e imagem Docker
- [x] Hospedagem decidida (Railway) e perfil `prod` pronto para ela
- [ ] Publicar no Railway: domínio, OAuth App e segredos de produção (passos manuais)
- [ ] Primeiro chamado e piloto de 9 chamados
- [ ] Front-end e publicação (Vercel e Railway)
- [ ] Catálogo de 60 chamados e lançamento

O plano detalhado, fase por fase, é mantido no Notion.

## Autor

**Breno Oliveira de Souza**, [@obrenoxs](https://github.com/obrenoxs)

## Licença

Distribuído sob a licença MIT.
