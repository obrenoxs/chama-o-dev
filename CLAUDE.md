# Chama o Dev

Plataforma que dá a devs sem experiência chamados (tickets) realistas, em repositórios-template do GitHub. MVP só Java. Dono do projeto: Breno (GitHub: obrenoxs). Ele está em formação e quer **entender** tudo o que você faz: cada item termina com um relatório explicativo (veja a skill `implementar-item`).

## Stack
Java 25, Spring Boot 4.2.0 (Spring Security 7, Hibernate 7, Jackson 3 em `tools.jackson`), Maven wrapper, PostgreSQL 17 (Docker Compose, container `chamaodev-db`), Flyway, JPA, **sem Lombok**. Pacote base: `io.github.obrenoxs.chamaodev`.

## Comandos
- `docker compose up -d`: sobe o Postgres de desenvolvimento.
- `./mvnw verify`: compila e roda todos os testes. Os de integração usam Testcontainers e **precisam do Docker ligado**.
- `./mvnw spring-boot:run`: roda a aplicação (o perfil `dev` lê o `.env`).
- Um item só está pronto com `./mvnw verify` verde.

## Arquitetura (docs/05-arquitetura.md)
Monólito modular: `user`, `ticket`, `progress`, `profile`, `authentication`, `github`, `shared`. Pacotes por módulo e, dentro, por camada (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`).
- Dependências: `progress` usa `user`, `ticket` e `github`; `profile` usa `progress`; `authentication` usa `user`; `user`, `ticket` e `github` não dependem de nenhum outro módulo. Sem ciclos.
- Um módulo usa o **service** do outro, nunca o repository (exceção: `@ManyToOne` entre entidades).
- Controller só fala com service e usa DTOs, nunca entidades.
- O `ArchitectureTest` (ArchUnit) faz essas regras valerem. Nunca enfraqueça uma regra para o teste passar: corrija o código.
- Antes de implementar, leia a seção relevante do doc 05 (login: seções 14 a 22; erros: seção 9; rotas: seções 7 e 18).

## Convenções de código
- Código, nomes de classes, commits e título do Pull Request em **inglês**. Documentação, relatórios e **descrição do Pull Request** em **português**.
- DTOs terminam em `Request` ou `Response`.
- Entidades: construtor `protected` vazio para o JPA, sem setters, mudança de estado por métodos com nome de regra, datas em `Instant`.
- Poucos comentários, só os necessários.
- O tempo vem de um `Clock` injetado (nunca `Instant.now()` solto na lógica de regra), para os testes controlarem o relógio.
- Propriedades: `@ConfigurationProperties` em `record` com `@Validated`. Nunca imprimir segredo no `toString()`.
- Erros da API: `BusinessException` (`shared.exception`) com status e `code`; formato `timestamp, status, code, message, path`. Exceções técnicas (como as do módulo `github`) não carregam status HTTP nem código de API: quem as captura converte.
- `@Transactional` onde há escrita. `open-in-view` está desligado (relacionamentos `LAZY` só dentro da transação) e lançar exceção desfaz a transação: quando um efeito precisa permanecer, devolva um resultado em vez de lançar.
- Fluxo que chama API externa (GitHub): nada de transação aberta durante a chamada. Leia e valide sem transação e grave num writer de transação curta (`UserTicketWriter`, `UserWriter`) que reconfere o estado; traduza os erros de concorrência fora dela.

## Testes
JUnit 5, AssertJ e Mockito. Integração: estenda `IntegrationTestBase` (Testcontainers, perfil `test`). Todo item com regra de negócio ou segurança tem teste, incluindo o caminho do erro e do ataque, não só o feliz. Quando a regra depender de concorrência, teste com várias threads de verdade (`CyclicBarrier`). O que precisa sobreviver a uma transação se confere por outra conexão (`JdbcTemplate`).

## Banco
Migrações Flyway em `src/main/resources/db/migration` (`V<n>__descricao.sql`). **Migração já aplicada é imutável**: mudou, vira versão nova. Nunca rode `flyway repair` nem edite `flyway_schema_history` para calar erro.

## Segurança (inegociável)
- Segredos nunca vão para o Git, para logs, para o chat nem para os relatórios. O `.env` está no `.gitignore`; o `.env.example` tem só os nomes, sem valores.
- **Não leia nem imprima o `.env`.** Para saber se uma variável está preenchida, conte sem mostrar: `grep -c '^NOME=.\{N,\}' .env`. Ou pergunte ao Breno.
- Valores de teste são falsos e óbvios (como no `application-test.yml`). Nunca copie segredo real para arquivo versionado.
- `GITHUB_API_TOKEN` é somente leitura de repositórios públicos e nunca recebe acesso ao repositório privado de soluções. O token do GitHub do usuário nunca vai para logs nem para o front-end.
- Segredo vazado: revogar primeiro, trocar depois.

## Fluxo de Git
- Uma branch por fase (`feat/<modulo-da-fase>`), criada a partir da `main` atualizada. **Nunca** commite, force-push ou faça merge na `main`.
- **Um commit por item do plano**, só quando o item inteiro está pronto e verde, com a mensagem exatamente como no plano (inglês, Conventional Commits).
- Antes de commitar: `git status` e `git diff --staged`. Adicione arquivos pelo nome (nunca `git add -A` nem `git add .` às cegas) e confirme que nenhum segredo entrou.
- Fim da fase: push da branch e Pull Request (título em inglês, descrição em português). **O merge é do Breno**, com "Create a merge commit", depois do CI verde.

## Como trabalhar com o Breno
O plano das fases fica em `.claude/plano/` (o status verdadeiro vem do `git log`). Use `/implementar-item <número>` para cada item e `/fechar-fase <número>` no fim. Em itens marcados **[SENSÍVEL]**, apresente o plano e espere o OK antes de editar. Seja honesto sobre o que não conseguiu verificar. Se algo no plano parecer errado ou inseguro, diga antes de implementar.
