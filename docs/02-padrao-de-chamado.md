# Chama o Dev: Padrão de Chamado

> Documento 02. Todo chamado do catálogo segue este padrão. O que varia entre chamados é o **domínio** (empresa, regras, problema). O que não varia é a **estrutura**.

## 1. Princípio

Cada chamado é um repositório independente, com empresa fictícia e código próprios (D-09, D-10). Para o catálogo não virar bagunça, a estrutura, a stack técnica e o formato dos documentos são **idênticos** em todos eles.

| Varia entre chamados | Fixo em todos os chamados |
|---|---|
| Empresa, setor e regras de negócio | Estrutura de pastas |
| Problema (feature ou bug) | Formato do ticket e dos documentos |
| Nível e tags | Stack técnica e forma de rodar |
| Tamanho do código (dentro da faixa do nível) | Workflow de CI |

## 2. Stack fixa (confirmada no chamado 001)

- Java 25 (LTS)
- Spring Boot **4.2.0** (versão definida no chamado 001 e repetida nos demais)
- Maven
- Spring Data JPA + **H2 em memória** (D-11)
- JUnit e Mockito, nas versões que vêm no `spring-boot-starter-test` (RestAssured ou MockMvc só quando o chamado exigir teste de API)
- Arquitetura em camadas (controller, service, repository)

Em H2, o banco é recriado a cada execução. Dados iniciais vêm de `data.sql` ou de um `CommandLineRunner`.

## 3. Nome do repositório

`chamado-<NNN>-<slug-curto>`, por exemplo `chamado-001-estorno-de-pedido`.

O número é sequencial e o mesmo `id` aparece no `chamado.yml`.

## 4. Estrutura de pastas

```
chamado-001-estorno-de-pedido/
├── README.md
├── chamado.yml
├── pom.xml
├── .github/
│   └── workflows/
│       └── ci.yml
├── docs/
│   ├── TICKET.md
│   ├── EMPRESA.md
│   ├── ARQUITETURA.md
│   ├── CONVENCOES.md
│   └── adr/
│       └── 0001-decisao-exemplo.md
└── src/
    ├── main/java/...
    ├── main/resources/
    │   ├── application.properties
    │   └── data.sql
    └── test/java/...
```

## 5. O que cada arquivo contém

### 5.1 `chamado.yml` (metadados)

Lido pela plataforma Chama o Dev para montar o catálogo. Se o formato mudar, todos os chamados precisam ser atualizados, então ele é definido uma vez e mantido estável.

```yaml
id: 1
titulo: Estorno de pedido não devolve o estoque
descricao-curta: Pedidos cancelados deixam o estoque incorreto.
tipo: BUG            # FEATURE | BUG
nivel: FACIL         # FACIL | MEDIO | DIFICIL
tags: [jpa, transacoes, testes-de-integracao]
java: 25
tempo-estimado-horas: 2
empresa: Mercadinho Rápido
```

As `tags` vêm sempre da lista oficial (seção 12), com 2 a 4 itens.

### 5.2 `README.md` (porta de entrada)

1. Nome da empresa e uma frase sobre o que ela faz.
2. Como rodar: `./mvnw spring-boot:run`.
3. Como testar: `./mvnw test`.
4. Como começar o chamado: "Leia `docs/TICKET.md`".
5. Como entregar: criar um repositório a partir do template, resolver, fazer push e informar o link na plataforma.

### 5.3 `docs/TICKET.md` (o coração do chamado)

Escrito como um ticket real, em tom de equipe de trabalho, nunca como enunciado de prova.

| Seção | Conteúdo |
|---|---|
| Cabeçalho | ID, tipo, nível, prioridade fictícia, quem abriu |
| Contexto | Por que esse chamado existe, na voz da empresa |
| Descrição | **FEATURE:** o que precisa existir. **BUG:** o que está acontecendo, passos para reproduzir, comportamento esperado vs. observado |
| Critérios de aceite | Lista numerada e verificável (CA-01, CA-02...) |
| Fora de escopo | O que não deve ser mexido |
| Restrições | "Não quebrar os testes existentes", prazos fictícios, etc. |

O ticket nunca entrega a solução. Dicas, se houver, ficam no fim do ticket, numa seção recolhida:

```html
<details>
<summary>Precisa de uma pista?</summary>

Texto da pista, que indica como investigar sem dizer o que mudar.

</details>
```

### 5.4 `docs/EMPRESA.md`

Quem é a empresa fictícia, o que o sistema faz e o vocabulário do domínio. Curto, uma página.

### 5.5 `docs/ARQUITETURA.md`

Mapa do código: pacotes, responsabilidades, fluxo principal de uma requisição e diagrama simples do modelo de dados. É o documento que o usuário lê para **entender um código que não escreveu**.

### 5.6 `docs/CONVENCOES.md`

Padrões do projeto: nomes, tratamento de exceções, formato das respostas de erro, estilo de commit. Serve para o usuário resolver o chamado respeitando as regras da casa.

### 5.7 `docs/adr/`

ADRs curtos (um parágrafo de contexto, decisão e consequência) explicando por que o sistema é como é. Mínimo de um por chamado.

## 6. Como o código nasce

Todo chamado parte de um sistema que **já funciona**, com um problema pontual.

| Tipo | Estado inicial do código | O usuário precisa |
|---|---|---|
| **BUG** | Há um defeito. Existe pelo menos um teste que reproduz o bug e **falha** | Corrigir sem quebrar os demais testes |
| **FEATURE** | Tudo funciona e passa nos testes, mas falta a funcionalidade pedida | Implementar conforme os critérios de aceite, **escrever os próprios testes** da nova funcionalidade e não quebrar os testes existentes |

Regras para quem cria o chamado:
- O branch `main` contém **apenas o estado inicial**, nunca a solução.
- A solução de referência fica em um repositório privado de mantenedores, para comparar e revisar a qualidade do chamado. No Chama o Dev, ele se chama `chamados-solucoes`, fica na mesma organização dos chamados e tem **uma pasta por chamado**. A solução é guardada como uma cópia do projeto com a correção aplicada (a partir de um patch), nunca no repositório público.
- O código inicial compila e o app sobe com `./mvnw spring-boot:run`.
- Em um BUG, **só** o teste do bug falha. Nenhum outro teste pode estar quebrado.
- O teste de um BUG reproduz o cenário como ele acontece de verdade. Recursos de teste que mudam o comportamento do ambiente podem esconder o defeito, e então o teste deixa de falhar. Antes de publicar, confirme que ele falha de fato.
- O histórico de commits do chamado é **neutro**. As mensagens descrevem a estrutura (`chore:`, `test:`, `docs:`, `ci:`) e nunca mencionam correção, defeito ou bug. O defeito já nasce junto com o código inicial, e não num commit próprio.

## 7. CI

Um único workflow idêntico em todos os chamados (`.github/workflows/ci.yml`): roda `./mvnw -B test` a cada push no branch principal. A plataforma lê o resultado pela API do GitHub e exibe o selo informativo (D-03).

Observado no chamado 001: ao criar um repositório a partir do template, o CI da cópia **dispara sozinho** logo após a criação. Num BUG, essa primeira execução já fica vermelha, que é o resultado esperado antes da correção.

## 8. Critérios de nível (provisórios)

> **Ainda não calibrados com pessoas.** Os números abaixo descrevem os 9 chamados do piloto, cujo nível foi estimado por quem os criou. O teste com pessoas resolvendo foi adiado (decisão de 2026-12-30), então não há tempo medido nem pontos de travamento. Revise esta seção quando houver.

| Critério | Fácil | Médio | Difícil |
|---|---|---|---|
| Classes em `src/main` | 15 a 22 | 23 a 35 | 23 a 35 |
| Linhas Java em `src/main` | até 500 | 600 a 900 | 600 a 900 |
| Entidades | 1 a 2 | 3 a 5 | 3 a 5 |
| `tempo-estimado-horas` (estimativa, não medição) | 1 a 2 | 3 a 4 | 5 ou mais |
| Foco | Ler o código e mexer em um ponto | Entender um fluxo e mudar sem quebrar os vizinhos | Ver o que não aparece numa leitura direta, ou decidir |

O tamanho do código separa o fácil dos demais, mas **não separa médio de difícil**. Um chamado é difícil quando atende a pelo menos um destes itens:

- regras que interagem entre si (por exemplo, uma máquina de estados com cálculo que depende do estado);
- defeito que não aparece seguindo uma única execução (por exemplo, concorrência);
- ambiguidade proposital que o usuário precisa resolver;
- regras duplicadas ou divergentes que precisam ser refatoradas sem mudar o que já funciona.

O tamanho da solução **não** é critério: no piloto, vai de 1 a 119 linhas adicionadas no fácil, de 5 a 200 no médio e de 38 a 475 no difícil. FEATURE pede mais código que BUG em qualquer nível.

## 9. Checklist de qualidade (antes de publicar um chamado)

- [ ] O repositório clona e roda em menos de 5 minutos, sem instalar nada além do JDK.
- [ ] `./mvnw test` mostra o resultado esperado (BUG: só o teste do bug falha; FEATURE: tudo passa).
- [ ] O `TICKET.md` tem critérios de aceite numerados e verificáveis.
- [ ] A solução de referência resolve o chamado: aplicada sobre uma cópia do projeto, **todos** os testes passam.
- [ ] O `main` não contém pistas da solução (comentários, nomes de método, histórico de commits).
- [ ] `chamado.yml` está completo e válido.
- [ ] README, EMPRESA, ARQUITETURA, CONVENCOES e pelo menos um ADR existem.
- [ ] O repositório está marcado como **Template repository** nas configurações do GitHub.
- [ ] O `mvnw` continua executável no Git (`git ls-files -s mvnw` mostra `100755`). No Windows ele pode perder o bit e aparecer como modificado, e essa mudança não deve ser commitada.
- [ ] Teste de usuário feito: uma cópia criada pelo "Use this template" clona, roda `./mvnw test` com o resultado esperado e dispara o CI.
- [ ] O chamado é único: não repete empresa nem problema de outro chamado.

## 10. Em aberto

- Calibrar os critérios de nível (seção 8) com 1 ou 2 pessoas resolvendo os chamados: tempo, onde travaram e o que não entenderam do ticket.

## 11. Decidido: testes em chamados de FEATURE

O usuário escreve os próprios testes (D-13). Consequências para o padrão:
- Todo ticket de FEATURE inclui um critério de aceite explícito: "a nova funcionalidade possui testes automatizados".
- O selo de CI de uma FEATURE prova que nada quebrou e que os testes do usuário passam, mas não prova sozinho que a funcionalidade está correta. Isso é aceito no MVP (D-03).
- Testes oficiais ocultos ficam para uma fase futura.

## 12. Tags de conceito

Cada chamado recebe de 2 a 4 tags, sempre em minúsculas e com hífen. A lista foi revisada após o piloto e mantida inteira: as tags que os 9 chamados não usaram continuam disponíveis para os próximos.

| Grupo | Tags |
|---|---|
| Persistência | `jpa`, `relacionamentos`, `consultas`, `transacoes`, `paginacao`, `n-mais-1` |
| API REST | `rest`, `validacao`, `tratamento-de-excecoes`, `dto`, `status-http` |
| Regras de negócio | `regras-de-negocio`, `maquina-de-estados`, `calculos-financeiros` |
| Segurança | `autenticacao`, `autorizacao` |
| Testes | `testes-unitarios`, `testes-de-integracao`, `mockito` |
| Java | `colecoes`, `streams`, `datas-e-horas`, `bigdecimal`, `concorrencia` |
| Qualidade | `refatoracao`, `solid`, `logs` |

## Histórico

| Data | Alteração |
|---|---|
| 2026-12-08 | Versão inicial |
| 2026-12-08 | Java 25 como padrão; testes de FEATURE escritos pelo usuário |
| 2026-12-08 | Lista inicial de tags do MVP (seção 12) |
| 2026-12-21 | Ajustes após o chamado 001: tags do exemplo do `chamado.yml`, stack confirmada (Spring Boot 4.2.0), regras de histórico neutro e de repositório de soluções, e novos itens no checklist (`mvnw` executável e teste de usuário) |
| 2026-12-30 | Após o piloto: critérios de nível provisórios (sem teste com pessoas), formato da pista e revisão das tags (lista mantida) |
