---
name: criar-chamados-piloto
description: Orquestra a criação dos chamados do piloto usando subagentes (um construtor por chamado, em paralelo, depois revisor independente). Uso - /criar-chamados-piloto [NNN ...]; sem argumento, começa pelo teste com um chamado.
argument-hint: "[NNN NNN ...]"
---

# /criar-chamados-piloto

Você é o **orquestrador**. Quem constrói são os subagentes `construtor-de-chamado`; quem revisa é o `revisor-de-chamado`; o `resolvedor-de-chamado` é opcional. Você coordena, confere e resume.

## 0. Portão: a tabela precisa estar aprovada
Leia a tabela do 11.01 em `.claude/plano/fase-11.md`. Se a linha de status não for `APROVADA`, mostre a tabela, **pare** e peça a aprovação ou os ajustes do Breno. Só depois de ele aprovar, troque o status para `APROVADA` (com a data).

## 1. Preparar
- Garanta `chamados-piloto/` e `chamados-piloto/_solucoes/` (ambos ignorados pelo Git do chama-o-dev; confira `.gitignore`).
- Garanta o chamado 001 em `chamados-piloto/_referencia/` (veja `/criar-chamado`, passo 0).

## 2. Quais chamados
- `$ARGUMENTS` vazio: **rodada piloto com UM chamado** (o 002). O Breno revisa o resultado antes de liberar o resto. É a forma barata de descobrir problemas no fluxo.
- Com números: construa só esses. Para "todos", use os que faltam da tabela.

## 3. Construir em paralelo
- Dispare os `construtor-de-chamado` **na mesma mensagem** (várias chamadas ao Agent em paralelo), no máximo **3 por vez** (Maven, CPU e custo).
- Para cada um, passe: o número, a linha completa da tabela, e a ordem "siga `.claude/skills/criar-chamado/SKILL.md`".
- Para o chamado de concorrência (008), avise que a validação usa `--repete 10`.

## 4. Conferir você mesmo
Quando cada construtor devolver, **rode você** `.claude/scripts/validar-chamado.sh NNN`. Não confie no relato do subagente.

## 5. Revisão independente
Para cada chamado aprovado pelo script, dispare `revisor-de-chamado` (em paralelo). Se o veredito trouxer problemas, devolva ao construtor com a lista (no máximo 2 rodadas por chamado) e valide de novo.

## 6. Teste de fumaça (opcional, só se o Breno pedir)
`resolvedor-de-chamado` em chamados já aprovados. Serve para achar ambiguidades no ticket. **Não** use o tempo dele para definir nível.

## 7. Relatório
Grave `.claude/relatorios/fase-11/11.02-resumo.md` com os 9 pontos do relatório padrão do projeto e, no topo, uma tabela:

| Nº | Empresa | Tipo | Nível | Validação | Revisor | Tempo dos testes | Atenção humana |
|---|---|---|---|---|---|---|---|

Em "Atenção humana": o que só o Breno consegue julgar (realismo do bug, clareza, ambiguidade). Explique ao final o que foi feito em subagentes e por quê (isolamento de contexto, paralelismo, revisor sem viés).

## Não faça
Push, criar repositórios, mexer no chama-o-dev fora de `.claude/relatorios/` e `.claude/plano/`, nem escrever a solução dentro de um chamado.
