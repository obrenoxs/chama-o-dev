---
name: implementar-item
description: Implementa um item do plano de fase do Chama o Dev (código, testes, verificação e commit) e entrega um relatório detalhado em português. Use quando o Breno pedir para implementar um item, como "6.07".
argument-hint: [número do item, ex. 6.07]
disable-model-invocation: true
---

# Implementar o item $ARGUMENTS

Siga as etapas na ordem. Não comece o item seguinte.

## 1. Preparar
1. Localize o item **$ARGUMENTS** nos arquivos de `.claude/plano/`. Leia o enunciado, as "Notas do item" e as "Decisões já tomadas" da fase.
2. Rode `git status`, `git branch --show-current` e `git log --oneline -15`. O `git log` é a verdade sobre o que já foi feito. **Pare e avise** se: a branch for `main`; houver alterações não commitadas que não sejam deste item; ou o item anterior não tiver commit.
3. Leia o código existente que o item toca e a seção do `docs/05-arquitetura.md` indicada (itens de front-end: `docs/08-arquitetura-front-end.md`, `docs/07-design-padrao.md` e a imagem da tela em `docs/telas/`). Siga o estilo do que já existe.

## 2. Plano curto
Escreva de 5 a 10 linhas: o que vai criar ou alterar, por quê, e o que vai testar. Se o item for **[SENSÍVEL]** (segurança, cookies, tokens, acesso) ou houver decisão de projeto em aberto, **pare e espere o OK do Breno** antes de editar. Nos demais, siga em frente.

## 3. Implementar
- Faça só o que o item pede. Se enxergar melhorias fora do escopo, anote como sugestão no relatório, sem implementar.
- Escreva os testes do item, incluindo o caminho do erro e do ataque.
- **Back-end:** rode `./mvnw verify`. **Front-end** (itens que mexem em `frontend/`): rode `npm --prefix frontend run verify` (lint, tipos, testes e build). Se falhar, ache a causa raiz e corrija. Nunca desative nem enfraqueça testes, regras de lint nem regras do ArchUnit. Se o Docker não estiver ligado, avise em vez de pular os testes de integração.
- **Telas:** depois do `verify`, siga os passos de `.claude/skills/conferir-tela/SKILL.md` (conferência visual contra a imagem do protótipo) e leve a tabela de diferenças ao relatório.

## 4. Revisar o próprio trabalho
Leia o `git diff` procurando: segredo, arquivo sobrando, import não usado, comentário desnecessário. Confira cada regra do `CLAUDE.md`, inclusive as de segurança (no front-end: token só em memória, nada sensível em `VITE_*`, sem HTML vindo da API, nenhum valor de cor, fonte ou raio solto fora do tema). Corrija o que encontrar e rode o `verify` de novo.

## 5. Commitar
Adicione os arquivos pelo nome, confira `git status` e `git diff --staged` e commite com a mensagem **exata** do plano. Não faça push (isso fica para o fechamento da fase).

## 6. Relatório do item (obrigatório)
Salve em `.claude/relatorios/fase-N/<item>.md` (pasta fora do Git) e mostre no terminal. Português, direto, sem enrolação, com diagramas simples em texto. O Breno é iniciante e quer entender o porquê. Estrutura:

1. **O que foi feito**: 3 a 5 linhas, e a lista de arquivos criados ou alterados.
2. **Como funciona**: o fluxo em um diagrama de texto; para cada classe nova, o que faz e por que existe.
3. **Por que assim**: decisões tomadas e alternativas descartadas, cada uma com o motivo. Inclua as armadilhas evitadas (rollback de transação, `LAZY` fora da transação, corrida entre requisições, e assim por diante).
4. **Segurança**: o que protege, contra qual ataque ou falha, e o que ainda **não** protege.
5. **Como conferir sozinho**: comandos e o resultado esperado; o que cada teste prova, um por um.
6. **Revise com atenção**: de 3 a 5 pontos que mais merecem a leitura do Breno, com o motivo.
7. **Para o caderno**: de 3 a 5 frases curtas com os conceitos.
8. **Perguntas de checagem**: 2 ou 3 perguntas, **cada uma com a resposta logo abaixo** (o Breno anota tudo).
9. **Pendências**: o que ficou para depois, dúvidas e sugestões fora do escopo.

Termine com o resultado do `./mvnw verify` (ou do `npm --prefix frontend run verify`), o hash e a mensagem do commit. Diga com honestidade qualquer coisa que não conseguiu verificar.
