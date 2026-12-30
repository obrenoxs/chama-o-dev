---
name: implementar-fase
description: Implementa uma fase inteira do Chama o Dev, item por item, com um commit e um relatório por item. Para nos itens que exigem o Breno.
argument-hint: [número da fase, ex. 6]
disable-model-invocation: true
---

# Implementar a fase $ARGUMENTS inteira

1. Leia o plano da fase em `.claude/plano/` (arquivo `fase-NN.md`, com zero à esquerda: fase 7 = `fase-07.md`, fase 10 = `fase-10.md`). Se não existir, **pare e avise**. Leia também o `git log` e descubra o primeiro item sem commit.
   - **Fases em blocos:** se o plano dividir a fase em blocos (cada um com a sua **branch**), trabalhe **só no primeiro bloco que ainda tem item sem commit**, na branch dele, e **pare no fim do bloco** (o PR de cada bloco é separado).
   - Se estiver na `main` com o `git status` limpo, atualize (`git pull`) e crie a branch da fase (ou do bloco) indicada no plano (`git switch -c <branch>`). É a única exceção à regra de nunca trabalhar na `main`. Em qualquer outra branch que não seja a da fase, pare e avise.
2. Ordem de execução: todos os itens pendentes, **deixando para o fim os que exigem o Breno** (ex.: teste manual de login real, 6.13). Os itens [SENSÍVEL] ficam juntos.
3. **Plano único dos itens [SENSÍVEL]:** antes de editar qualquer um deles, apresente um plano curto e conjunto (arquivos, decisões, riscos) e espere o OK do Breno. Itens não sensíveis seguem sem parar.
4. Para CADA item, siga exatamente a skill `implementar-item` (implementar, testes, `./mvnw verify` verde, revisão do diff, **um commit com a mensagem do plano**, relatório em `.claude/relatorios/fase-N/<item>.md`). Nunca junte dois itens num commit. Não use `/clear`: o estado fica no git e nos relatórios.
5. Se um item falhar depois de duas tentativas sérias de correção, **pare** e explique a causa. Não enfraqueça testes nem regras do ArchUnit.
6. Ao terminar os itens automáticos, mostre uma tabela: item, commit, resultado do verify, ponto de atenção. Diga quais itens ficaram com o Breno e o que ele precisa fazer. Não rode `fechar-fase` sozinho.
