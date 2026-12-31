---
name: criar-chamado
description: Cria UM chamado completo do piloto (projeto Spring Boot, documentos, testes, solução de referência separada) seguindo o docs/02. Uso - /criar-chamado NNN
argument-hint: "NNN"
---

# /criar-chamado NNN

Constrói o chamado `$ARGUMENTS`. Este é o passo a passo do construtor. Para vários chamados, use `/criar-chamados-piloto` (ele chama este fluxo em subagentes).

## 0. Antes de começar
- Leia `docs/02-padrao-de-chamado.md` e a linha deste chamado na tabela de `.claude/plano/fase-11.md` (empresa, tipo, nível, tags, ideia). Se a linha não existir ou a tabela não estiver **APROVADA**, pare e avise.
- O chamado 001 é a referência (`chamados-piloto/_referencia/chamado-001-estorno-de-pedido`). Se não existir, tente `git clone https://github.com/chamaodev-chamados/chamado-001-estorno-de-pedido chamados-piloto/_referencia/chamado-001-estorno-de-pedido`; se falhar, peça o caminho ao Breno.
- Escolha o `<slug>` curto e crie `chamados-piloto/chamado-NNN-<slug>/`.

## 1. Esqueleto (copie da referência, ajuste o mínimo)
`pom.xml` (mesma stack: Java 25, Spring Boot 4.2.0, JPA, H2, starter-test), `mvnw` + `.mvn/` (com bit executável), `.gitignore` (inclui `target/`), `.github/workflows/ci.yml` **idêntico** ao do 001, `application.properties`.

## 2. Domínio e código inicial
- Empresa fictícia **nova** (não repita empresa nem problema de outro chamado de `chamados-piloto/`).
- Sistema que **já funciona**, em camadas (controller, service, repository), pacote base próprio da empresa. Dados iniciais em `data.sql`.
- Tamanho dentro da faixa do nível (seção 8 do doc 02). Código realista: nomes de negócio, não `Foo/Bar`.
- **BUG:** o defeito nasce junto com o código (nenhum commit "introduz bug"). Deve ser um erro **plausível**, do tipo que um dev de verdade comete, e não um erro de digitação. Escreva o teste que o reproduz **no cenário real**: sem `@Transactional` no teste, mock ou profile que mude o comportamento e esconda o defeito. Só ESSE teste falha; todos os outros passam.
- **FEATURE:** tudo passa; falta a funcionalidade pedida. O usuário escreverá os testes dela.
- O app sobe com `./mvnw spring-boot:run`.

## 3. Documentos (em português, voz de equipe real)
`README.md` (5 itens da seção 5.2), `chamado.yml` (formato da seção 5.1, tags da lista oficial, 2 a 4), `docs/TICKET.md` (cabeçalho, contexto na voz da empresa, descrição, critérios CA-01..., fora de escopo, restrições, **pista recolhida** em `<details>`; em FEATURE, um CA exigindo testes automatizados), `docs/EMPRESA.md` (1 página), `docs/ARQUITETURA.md` (pacotes, fluxo de uma requisição, diagrama do modelo), `docs/CONVENCOES.md`, `docs/adr/0001-...md`.
Para o usuário: o ticket nunca entrega a solução; a mensagem de falha do teste do BUG deve ajudar a **entender o problema**, sem apontar a linha errada.

## 4. Solução de referência (fora do repositório do chamado)
- Aplique a solução numa cópia e gere `chamados-piloto/_solucoes/NNN/solution.patch` com `git diff` (caminhos relativos à raiz do projeto). Em FEATURE, o patch inclui também os testes que o usuário escreveria.
- Crie `chamados-piloto/_solucoes/NNN/validacao.properties`:
  - BUG: `expected-failing=NomeDaClasseDeTeste#nomeDoMetodo`
  - FEATURE: `expected-failing=` (vazio)
- Nunca deixe a solução na pasta do chamado.

## 5. Git (dentro da pasta do chamado)
`git -C chamados-piloto/chamado-NNN-<slug> init -b main`, `add -A`, um único commit: `chore: initial project structure`. Confirme `git ls-files -s mvnw` = `100755`.

## 6. Validar
Rode `/validar-chamado NNN` (use `--repete 10` se o bug envolver concorrência ou tempo). Corrija até aprovar, no máximo 3 rodadas.

## 7. Entrega
Resumo curto + a lista do que um humano precisa olhar (realismo do bug, clareza do ticket, ambiguidades propositais). Sem push, sem criar repositório remoto: isso é com o Breno.
