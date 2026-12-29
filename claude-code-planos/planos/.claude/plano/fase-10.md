# Fase 10: qualidade, documentação da API e entrega do backend (branch `feat/backend-delivery`)

Objetivo: backend pronto para o front-end consumir e para ser publicado. Documentos: `docs/05` (todas as partes), README.

## Estado inicial
- Fases 0 a 9 concluídas e mescladas. Crie a branch: `git switch main && git pull && git switch -c feat/backend-delivery`.
- `application.yml` tem o perfil `dev` (lê o `.env`, usa `db/dev` com dados de teste, `cookie-secure: false`) e o perfil de testes; **não existe perfil de produção**. `app.frontend.redirect-url` está fixo em `http://localhost:5173/auth/callback`. O `docker-compose.yml` sobe só o Postgres (`chamaodev-db`).
- O Actuator já está no `pom.xml`; o `loginFilterChain` já libera `GET /actuator/health` e bloqueia o resto.
- CI: `.github/workflows/ci.yml` roda `./mvnw -B verify`.

## Decisões já tomadas
1. **Perfil `prod`** (item 10.05): sem `db/dev` (nada de dados de teste), `cookie-secure: true`, datasource e `app.frontend.redirect-url` vindos do ambiente **sem valor padrão** (`${FRONTEND_REDIRECT_URL}`, falha ao subir se faltar), documentação interativa da API **desligada**, `health` sem detalhes.
2. **Documentação da API** (springdoc): ligada só em `dev`. Confirme na documentação oficial do springdoc qual versão é compatível com Spring Boot 4.2; se não houver versão estável compatível, **pare e avise o Breno** em vez de inventar. O esquema de segurança é Bearer JWT; exemplos de erro seguem o formato único do `docs/05` seção 9 (`timestamp, status, code, message, path`).
3. **CORS:** a recomendação é **mesmo site** (front-end e API sob o mesmo domínio, atrás de um proxy), caso em que não há CORS. Mesmo assim, deixe a configuração pronta e **desligada por padrão**: `app.cors.allowed-origins` (lista; vazia = sem CORS). Com origens: `allowCredentials(true)` (o cookie do refresh precisa), origens **exatas** (nunca `*`), métodos `GET, POST, PUT, PATCH, DELETE`, cabeçalhos `Authorization` e `Content-Type`. Registre no `docs/05` o motivo: o cookie `SameSite=Lax` não vai em requisição entre **sites** diferentes, então front-end e API precisam estar no mesmo site (mesmo domínio registrável) para o `refresh` funcionar.
4. **Imagem Docker:** em vários estágios (build com JDK 25 e Maven Wrapper, execução com JRE 25), usuário **não root**, `.dockerignore` (exclui `.env`, `.git`, `target`, `.claude`, `.idea`), sem segredos na imagem. O `docker-compose.yml` ganha o serviço `app` sob o **profile do Compose `full`**, para que `docker compose up -d` continue subindo só o banco (os testes e o dia a dia não mudam) e `docker compose --profile full up --build` suba tudo. O `app` espera o banco ficar saudável e recebe as variáveis por `environment` com `${VAR}` (lidas do `.env`).
5. **Cobertura (JaCoCo):** use a versão mais recente com suporte a Java 25 (confirme nas notas de versão). Primeiro **meça**; depois defina uma regra mínima de cobertura de linhas **por pacote** de `progress.service` e `authentication.service` pouco abaixo do medido (arredondado), para o build proteger contra regressões sem falhar à toa. Exclua `dto`, `config`, `package-info` e a classe `main`. Relate os números reais.
6. **Logs:** nenhum log pode conter token de acesso, refresh token, `client_secret`, cabeçalho `Authorization`, valor de cookie ou senha do banco. Revise **todos** os pontos de log (`grep` por `log.`), e prove com um teste que captura os logs (appender do Logback) durante os fluxos de reuso de refresh token, erro 401 do GitHub e falha de login, usando valores falsos conhecidos e conferindo que eles não aparecem.
7. **Entrega:** a tag `backend-mvp` é criada **depois do merge** na `main`. O Claude Code só prepara o comando (`git tag -a backend-mvp -m "..."` e `git push origin backend-mvp`) para o Breno rodar.
8. **Hospedagem (decidida pelo Breno em 2026-12-29):** backend e PostgreSQL no **Railway** (plano Hobby); front-end na **Vercel**, depois. O Railway constrói o `Dockerfile` da raiz direto do GitHub (deploy da `main`, com "Wait for CI" ligado). **Sem GHCR** e **sem token ou secret do Railway no GitHub**: o repositório não guarda nenhuma credencial de deploy. Perfil `prod` para o Railway: porta por `${PORT:8080}`; `server.forward-headers-strategy=framework` (o proxy do Railway termina o TLS, e o `redirect_uri` do OAuth precisa sair `https`); `cookie-secure`; sem `db/dev`; `health` sem detalhes. Datasource só por `DB_URL`, `DB_USER`, `DB_PASSWORD`, sem valor padrão, montados no painel com referências ao serviço Postgres pela **rede privada** (sem TCP proxy público). Para segurar o custo: heap limitado no `Dockerfile` e pool Hikari pequeno. App Sleeping ligado; limites de gasto (alerta US$ 5, hard limit US$ 10, Agent em 0); desligamento depois de ~5 dias (apagar o projeto inteiro, cancelar o Hobby, remover o cartão). Backup: `pg_dump` manual antes de desligar (registrado no `docs/03`), junto com a ressalva de que o app dorme e acorda em cerca de 1 minuto.

## Itens

### 10.01 [SENSÍVEL] Documentação da API (springdoc)
Dependência, configuração (ligada só em `dev`, via propriedade), metadados, `@Tag` por módulo, esquema Bearer, exemplos de erro por rota (todos os `code` do `docs/05` seção 9). As rotas da documentação são liberadas no `SecurityConfig` **apenas** quando a propriedade a liga (em `prod` continuam bloqueadas). Teste: com a documentação desligada, `/v3/api-docs` e `/swagger-ui/**` não respondem 200; ligada, a rota pública `/api/tickets` e as de `/api/me/**` aparecem. Nenhuma rota de negócio muda de comportamento.
Commit: `docs: add openapi documentation`

### 10.02 [SENSÍVEL] CORS
Decisão 3. `app.cors.allowed-origins` em `shared.config`, ligada ao `apiFilterChain`. Testes: sem origens configuradas, nenhum cabeçalho CORS; com uma origem: pré-voo (`OPTIONS`) aceito para ela, recusado para outra, `Access-Control-Allow-Credentials: true` e origem **ecoada exata**, nunca `*`; as rotas continuam protegidas.
Commit: `feat(shared): configure cors`

### 10.03 JaCoCo
Decisão 5. O relatório sai em `target/site/jacoco` no `verify`. Mostre os números de `progress` e `authentication` no relatório do item e aponte **lacunas relevantes** (por regra de negócio, não só por porcentagem). Se faltar teste importante, **adicione** (commits `test(...)` próprios) antes de fixar o mínimo.
Commit: `build: add jacoco coverage report`

### 10.04 [SENSÍVEL] Health e logs seguros
Exponha só `health` (`management.endpoints.web.exposure.include=health`, detalhes desligados, sondas de liveness e readiness ligadas) e confirme que as sondas também estão liberadas no `SecurityConfig` (`/actuator/health/**`, só `GET`). Revisão de logs (decisão 6) com o teste de captura. Não registre corpo de requisição nem cabeçalhos.
Commit: `feat(shared): add health check and safe logging`

### 10.05 [SENSÍVEL] Dockerfile, perfil `prod` e Compose completo
Decisões 1 e 4. `Dockerfile`, `.dockerignore`, perfil `prod` no `application.yml`, serviço `app` no `docker-compose.yml` (profile `full`) com `healthcheck` pelo `/actuator/health`, e a lista de variáveis no `.env.example` (só nomes): `FRONTEND_REDIRECT_URL`, `ADMIN_GITHUB_IDS` e as já existentes. Se o Docker estiver disponível, **construa a imagem e suba o conjunto** com valores falsos para conferir que o `/actuator/health` responde 200 e que a aplicação **não sobe** sem `JWT_SECRET` ou `FRONTEND_REDIRECT_URL`; se não estiver, diga isso com clareza no relatório. A imagem não pode conter `.env` nem segredos (confira com `docker history` ou `docker run ... ls`).
Commit: `build: add dockerfile and full compose`

### 10.06 [MANUAL, do Breno] Railway: domínio, OAuth e segredos de produção
O Claude Code **não executa**. Ele escreve `.claude/relatorios/fase-10/10.06-roteiro.md` para o **Railway** (decisão 8): gerar o domínio público do serviço; **OAuth App novo** de produção (retorno `https://<domínio>/login/oauth2/code/github`); novo `GITHUB_API_TOKEN` somente leitura, só repositórios públicos e **sem acesso** ao repositório privado de soluções; novo `JWT_SECRET` (`openssl rand -base64 32`); `ADMIN_GITHUB_IDS`; `FRONTEND_REDIRECT_URL` provisório; como montar `DB_URL`, `DB_USER` e `DB_PASSWORD` no painel com referências ao serviço Postgres pela rede privada; App Sleeping; limites de gasto; desligamento e backup. Todos os valores são definidos **no painel Variables do Railway, nunca no chat nem no Git**. Sem commit.

### 10.07 Perfil `prod` para o Railway e controle de custo
Substitui o antigo "pipeline de deploy" (decisão 8: sem GHCR, sem workflow de deploy, sem credencial no GitHub). `application.yml` (perfil `prod`): `server.port: ${PORT:8080}`, `server.forward-headers-strategy: framework`, pool Hikari pequeno. `Dockerfile`: heap limitado (`-XX:MaxRAMPercentage`), ajustável por `JAVA_OPTS`. Testes: o perfil `prod` resolve `PORT`, forward headers, pool e `flyway.locations` sem `db/dev`; com `forward-headers-strategy=framework` e `X-Forwarded-Proto: https` o `redirect_uri` do login sai `https`, e sem a propriedade sai `http` (prova de por que ela é necessária). Registrar a decisão no `docs/05`.
Commit: `build: configure prod profile for railway`

### 10.08 Revisão final e documentação
1. Monte uma tabela **regra → teste** (RN-01 a RN-41, exceto as revogadas) e **rota → teste** a partir da tabela "Cobertura" da Notion e do `docs/05`. Para cada lacuna, escreva o teste que falta (commits `test(<módulo>): ...`, um por assunto) e mostre a tabela ao Breno.
2. Atualize o README (status, funcionalidades prontas, tabela de rotas, como rodar com e sem o Compose completo, perfis, variáveis, CORS e mesmo site, roadmap) e os documentos 03, 04 e 05 onde a implementação divergiu.
3. Preparar (sem executar) a tag: comandos da decisão 7.
Commit: `docs: update docs after backend delivery`

### 10.08b Revisão após a decisão de hospedagem
Documentar no `docs/03` (RN-40: estratégia de backup, `pg_dump` manual antes de desligar; ressalva do app que dorme e acorda em cerca de 1 minuto), no `docs/05` (nova seção da hospedagem) e no README; revisão final e comando da tag `backend-mvp` (só preparado).
Commit: `docs: document railway deployment`

## Fim da fase
`/fechar-fase 10`. Depois do merge, o Breno cria e envia a tag `backend-mvp`.
