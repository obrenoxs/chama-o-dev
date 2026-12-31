# Fase 11: piloto dos 9 chamados (branch `docs/pilot-calibration`)

**Objetivo:** 9 chamados (3 fáceis, 3 médios, 3 difíceis), calibrar os níveis e fechar os critérios objetivos (D-06, D-07).

A branch só é usada nos commits do `chama-o-dev` (11.05 e 11.06). Os chamados vivem em **repositórios próprios** (org `chamaodev-chamados`), então o trabalho de criação acontece na pasta `chamados-piloto/`, **ignorada pelo Git** do chama-o-dev.

> **Andamento (2026-12-30, decisão do Breno):** o teste "Use this template" do 11.03 e o teste com pessoas (11.04) foram adiados. Os critérios de nível do 11.05 são provisórios. O arquivo do 11.06 está pronto, mas o cadastro ainda não foi executado.

## Quem faz o quê

| Item | Executor | Observação |
|---|---|---|
| 11.01 | Breno aprova | Tabela proposta abaixo. Sem commit |
| 11.02 | `/criar-chamados-piloto` (subagentes) | Sem commit no chama-o-dev; 1 commit em cada chamado |
| 11.03 | Script + Breno | Verificação automática vem do 11.02; o teste "Use this template" real é do Breno |
| 11.04 | **Só humanos** | Breno + 1 ou 2 pessoas, com `.claude/modelos/anotacoes-piloto.md` |
| 11.05 | Claude Code rascunha, **Breno decide** | Commit `docs: define difficulty criteria after pilot` |
| 11.06 | Claude Code prepara, **Breno executa** | Commit `chore(ticket): register pilot tickets` |

Use `/implementar-item 11.05` e `/implementar-item 11.06`. **Não** use `/implementar-fase 11`: os itens 11.01 a 11.04 não são commits do chama-o-dev.

## Decisões da fase

1. **Pasta de trabalho:** `chamados-piloto/` (ignorada no `.gitignore`). Cada chamado é um repositório git independente dentro dela; as soluções ficam em `chamados-piloto/_solucoes/NNN/` (fora de qualquer repositório de chamado).
2. **A solução nunca fica no chamado.** Vai como `solution.patch`; depois o Breno a copia para o repositório privado `chamados-solucoes`, na pasta do chamado.
3. **Validação automática obrigatória** antes de qualquer humano ver o chamado: `.claude/scripts/validar-chamado.sh`. Roda num clone limpo do que foi commitado, igual ao "Use this template".
4. **A IA constrói e revisa, mas não calibra.** O tempo que a IA leva para resolver não mede a dificuldade para um dev iniciante. O nível se calibra com pessoas (11.04).
5. **Revisão independente:** o revisor não participa da construção, para não herdar os pontos cegos do construtor.
6. **Começar por UM chamado** (002) como teste do fluxo, revisar e só então liberar os outros 7, no máximo 3 em paralelo.
7. **Teste do bug determinístico:** o teste que reproduz o BUG deve falhar **sempre**. Para concorrência, valida com `--repete 10`.
8. **Experiência do usuário primeiro:** README de 5 linhas, ticket em voz de equipe, mensagem de falha do teste que ensina o problema sem apontar a linha, pista recolhida, `ARQUITETURA.md` que orienta em código alheio.
9. **Segurança:** sem segredo nem token em chamado nenhum; o `chamados-solucoes` é privado e o `GITHUB_API_TOKEN` da plataforma **nunca** recebe acesso a ele.
10. **Tags da lista oficial** (docs/02, seção 12). Tags que faltarem ou sobrarem são anotadas no 11.05, e a lista só é alterada lá.

## 11.01: os 9 chamados propostos

**Status: APROVADA** (2026-12-29, por Breno).

O 001 já existe (Mercadinho Rápido). Faltam 002 a 009: 2 fáceis, 3 médios, 3 difíceis. 5 BUGs e 4 FEATUREs no total, com domínios diferentes e as tags espalhadas pelos 7 grupos.

| Nº | Empresa (fictícia) | Tipo | Nível | Tags | Ideia do problema |
|---|---|---|---|---|---|
| 001 | Mercadinho Rápido | BUG | FACIL | jpa, transacoes, testes-de-integracao | (já pronto) estorno não devolve o estoque |
| 002 | FitCerto (academia) | BUG | FACIL | datas-e-horas, testes-unitarios | Mensalidade aparece como vencida um dia antes (limite de data errado) |
| 003 | Páginas & Café (biblioteca) | FEATURE | FACIL | validacao, dto, status-http, tratamento-de-excecoes | Cadastro de leitor aceita e-mail e CPF inválidos; validar e devolver erro padronizado |
| 004 | VetAmigo (clínica veterinária) | FEATURE | MEDIO | regras-de-negocio, consultas, testes-de-integracao | Agendamento de consulta sem permitir conflito de horário do veterinário |
| 005 | Prato Feito Express (delivery) | BUG | MEDIO | bigdecimal, calculos-financeiros, testes-unitarios | Frete e desconto somam centavos errados em alguns pedidos |
| 006 | Aprende+ (escola) | BUG | MEDIO | n-mais-1, jpa, relacionamentos, paginacao | Listagem de turmas lenta: dezenas de consultas por página |
| 007 | RotaLivre (locadora de carros) | FEATURE | DIFICIL | maquina-de-estados, regras-de-negocio, calculos-financeiros | Fluxo da locação (reserva, retirada, devolução, multa por atraso) respeitando transições válidas |
| 008 | Cofrinho (banco digital) | BUG | DIFICIL | concorrencia, transacoes, jpa | Duas transferências simultâneas deixam o saldo inconsistente |
| 009 | Feira Online (marketplace) | FEATURE | DIFICIL | refatoracao, regras-de-negocio, autorizacao | Regras de comissão ambíguas e duplicadas; refatorar e adicionar nova regra sem quebrar as existentes, com vendedor vendo só os próprios dados |

Cuidados por chamado:
- **008:** o teste precisa reproduzir a corrida de forma determinística (por exemplo, com `CountDownLatch`), não por sorte. Valide com `--repete 10`.
- **009:** a ambiguidade é proposital (nível difícil), mas precisa estar descrita no ticket de modo que o usuário saiba onde decidir.
- **009 (decidido em 2026-12-29):** sem Spring Security; o vendedor é identificado por um cabeçalho HTTP simulado na requisição, e o ticket deixa claro que é uma simplificação.
- **006:** o teste do bug deve contar consultas (por exemplo, `Statistics` do Hibernate), não medir tempo.

## Qualidade por chamado (a barra de "pronto")

Além do checklist da seção 9 do doc 02:
- O bug é plausível, do tipo que um dev real comete.
- O ticket cabe numa leitura de 5 minutos e os CAs são verificáveis.
- Quem clona consegue rodar em menos de 5 minutos, sem instalar nada além do JDK.
- O código é legível, com nomes de negócio, sem `Foo/Bar` e sem pistas.

## 11.02: criar os chamados 002 a 009
**Executor:** `/criar-chamados-piloto`. **Sem commit no chama-o-dev.** Em cada chamado, um único commit: `chore: initial project structure`.
- Rodada piloto com o 002; depois os demais, em lotes de até 3.
- Entrega: pastas em `chamados-piloto/`, soluções em `chamados-piloto/_solucoes/`, relatório em `.claude/relatorios/fase-11/11.02-resumo.md`.
- Depois, **o Breno** (por chamado): criar o repositório na org `chamaodev-chamados`, marcar **Template repository** (Settings → General), `git remote add origin ...` e `git push -u origin main`, e copiar a pasta de `_solucoes/NNN` para o `chamados-solucoes` privado.

## 11.03: testar cada um como usuário
- **Automático (já no 11.02):** `/validar-chamado NNN` clona o commitado, roda os testes e confere o resultado esperado e a solução de referência.
- **Opcional:** `resolvedor-de-chamado` tenta resolver e lista ambiguidades. **Não** mede dificuldade.
- **Manual (Breno):** em cada repositório publicado, "Use this template", clonar a cópia, `./mvnw test`, confirmar que o CI dispara, e resolver. Anotar o tempo em `chamados-piloto/_piloto/anotacoes.md` (modelo em `.claude/modelos/anotacoes-piloto.md`).

## 11.04: 1 ou 2 pessoas resolvem
Só humanos. Peça que resolvam sem ajuda de IA, pensando em voz alta. Anote: tempo, onde travou, o que não entendeu do ticket. A anotação é o insumo do 11.05.

## 11.05: ajustar níveis e critérios objetivos
**Commit:** `docs: define difficulty criteria after pilot`
- Rode `.claude/scripts/metricas-chamado.sh` (classes, linhas, testes, tamanho da solução) e junte com as anotações do 11.04.
- Claude Code **rascunha** no doc 02: faixas objetivas por nível (nº de classes, linhas, arquivos e linhas alteradas na solução, tempo mediano de quem resolveu), ajuste dos níveis que não se confirmaram, revisão das tags (as que ninguém usou saem, as que faltaram entram) e a seção "Em aberto" resolvida.
- **O Breno decide** os números. Se os dados forem poucos, o rascunho diz isso em vez de inventar critério.
- Atualize o histórico do doc 02.

## 11.06: cadastrar os 9 na plataforma
**Commit:** `chore(ticket): register pilot tickets`
- Claude Code lê o DTO da rota `POST /api/admin/tickets` (Fase 9) e escreve `http/admin-pilot-tickets.http`, com um corpo por chamado, o token lido de `http-client.private.env.json` (fora do Git).
- **O Breno executa** o arquivo contra o ambiente escolhido e confere o catálogo.
- Atenção: em produção no Railway efêmero, os cadastros somem quando o projeto for deletado. Vale registrar quando a plataforma for subir de verdade.
- Nenhum segredo no arquivo.

## Fechamento
`/fechar-fase 11` depois do 11.06. O PR leva só 11.05 e 11.06. Atualizar o checklist do Notion com o resultado do piloto.
