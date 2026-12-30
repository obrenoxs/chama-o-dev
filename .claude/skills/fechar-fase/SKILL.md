---
name: fechar-fase
description: Fecha a fase atual do Chama o Dev: confere o build, atualiza a documentação, sobe a branch e prepara o Pull Request. O merge é sempre do Breno.
argument-hint: [número da fase, ex. 6]
disable-model-invocation: true
---

# Fechar a fase $ARGUMENTS

1. Confira: `git status` limpo, branch de feature (nunca `main`), todos os itens da fase com commit (compare `.claude/plano/` com o `git log`) e a verificação verde: `./mvnw verify` e, se o bloco mexeu em `frontend/`, também `npm --prefix frontend run verify`. Se algo faltar, pare e avise. Se o plano da fase tiver blocos, feche só o bloco da branch atual.
2. Veja se a fase mudou algo que a documentação descreve (tabelas, decisões e propriedades do `docs/05-arquitetura.md` ou do `docs/08-arquitetura-front-end.md`, por exemplo). Se sim, mostre ao Breno o diff proposto, atualize e faça um **commit de docs separado** (`docs: ...`).
3. `git push -u origin <branch>` (a permissão será pedida ao Breno).
4. Prepare o Pull Request: título em inglês no estilo Conventional Commits; descrição em **português** com as seções "O que muda", "Como testar" e "Observações" (o que não foi coberto ou verificado). Se o `gh` estiver instalado e autenticado, use `gh pr create`. Se não, imprima o título e a descrição para ele colar no GitHub.
5. Explique o que vem agora: esperar o CI ficar verde; o Breno faz o merge com "Create a merge commit"; depois `git checkout main`, `git pull` e `git branch -d <branch>`.
6. Gere o **resumo da fase** em `.claude/relatorios/fase-N/resumo.md`: o que foi construído; as decisões principais e os motivos; um glossário dos conceitos; e uma lista de perguntas de entrevista que essa fase permite responder, **cada uma com a resposta**.

Nunca faça o merge e nunca use `--force`.
