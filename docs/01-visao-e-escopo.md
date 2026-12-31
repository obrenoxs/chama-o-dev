# Chama o Dev: Visão e Escopo do MVP

> Documento 01. Toda dúvida do tipo "isso cabe no projeto?" se resolve aqui.
> Alterações neste documento só entram de forma consciente, registradas na seção de Histórico.

> **Nomenclatura:** este documento usa os termos do domínio em português (chamado, usuário, `EM_ANDAMENTO`...). No código eles são em inglês; a tabela de equivalência está no documento 04, seção 2.

## 1. Propósito (fixo durante todo o projeto)

Permitir que devs sem experiência profissional pratiquem o dia a dia real de desenvolvimento: entender um código que não escreveram, ler documentação, implementar sem quebrar o que já existe e corrigir bugs.

Cada atividade é um **chamado**: um repositório completo, com o contexto de uma empresa fictícia, ticket, critérios de aceite e testes. Não é um exercício isolado de algoritmo.

## 2. Problema

Quem ainda não trabalha na área não tem o que mostrar além de projetos próprios, e projeto próprio não treina o que o trabalho exige. Faltam espaços para praticar tarefas cotidianas de um desenvolvedor num contexto realista e registrar isso no currículo.

## 3. Público

- **Primeiro:** o próprio criador (portfólio e aprendizado).
- **Depois:** outros devs iniciantes que queiram experiência prática.

## 4. Glossário

| Termo | Significado |
|---|---|
| **Chamado** | Uma atividade: um repositório template com ticket, código base, documentação e testes |
| **Tipo** | `FEATURE` (nova implementação) ou `BUG` (correção de bug ou inconsistência) |
| **Nível** | `FACIL`, `MEDIO` ou `DIFICIL` |
| **Tag de conceito** | Conceito praticado no chamado (ex.: JPA, validação, exceções, testes) |
| **Solução** | Link do repositório do usuário com o chamado resolvido |

## 5. O que entra no MVP

- Catálogo de chamados em **Java/Spring**, em 3 níveis e 2 tipos.
- Listagem **paginada por nível**, com título e descrição curta.
- Fluxo de estados por usuário: **Disponível → Em andamento → Concluído**.
- Ao concluir, o usuário informa o **link da solução**.
- Leitura do resultado do CI do repositório do usuário pela API do GitHub, exibido como selo **informativo** (não bloqueia a conclusão).
- **Perfil** com histórico e estatísticas (conteúdo exato a definir, ver seção 9).
- **Login com GitHub** (OAuth 2.0). Não haverá login com e-mail e senha.
- Chamados criados pelos mantenedores, publicados como **repositórios template** no GitHub.
- **Front-end web** com as telas principais (catálogo, detalhe do chamado, meus chamados, perfil), prototipado antes no Penpot. A API é construída primeiro.

## 6. O que NÃO entra no MVP

- Outras linguagens além de Java.
- Recomendação ou sorteio automático de chamados.
- Estado "abandonado".
- Refazer um chamado já concluído.
- Testes ocultos, sandbox de execução de código ou validação automática bloqueante.
- Revisão de PR por IA ou por pessoas.
- Criação de chamados por usuários comuns.

## 7. Fluxo de estados

O estado pertence à relação **usuário-chamado**, não ao chamado. O chamado é global; cada usuário tem o seu próprio status.

```
DISPONIVEL ──(iniciar)──▶ EM_ANDAMENTO ──(concluir + link da solução)──▶ CONCLUIDO
```

- Não há limite de chamados em andamento ao mesmo tempo.
- Ao iniciar, o chamado sai da lista geral do usuário e vai para a aba "Em andamento".
- Ao concluir, o chamado não volta para a lista (não pode ser refeito no MVP).

## 8. Como o usuário comprova a conclusão

1. **Link da solução** enviado pelo usuário (repositório ou PR).
2. **Selo de CI** lido pela API do GitHub (último run do branch principal), apenas informativo.

Decisão consciente: no MVP a confiança é do usuário. Quem trapaceia só prejudica o próprio portfólio. Todo chamado já nasce com testes e workflow de CI, para que a validação automática possa ser adicionada depois sem refazer os chamados.

## 9. Decisões tomadas

| # | Decisão |
|---|---|
| D-01 | Um repositório template por chamado (botão "Use this template" do GitHub) |
| D-02 | Estado por usuário-chamado: `DISPONIVEL`, `EM_ANDAMENTO`, `CONCLUIDO` |
| D-03 | Comprovação por link da solução + selo de CI informativo |
| D-04 | Login apenas com GitHub (OAuth 2.0) |
| D-05 | Chamado concluído não pode ser refeito no MVP |
| D-06 | Piloto de 9 chamados (3 fáceis, 3 médios, 3 difíceis, misturando FEATURE e BUG) antes de escalar para 60 |
| D-07 | Os níveis são calibrados comparando chamados reais lado a lado, não em abstrato |
| D-08 | Todo chamado já nasce com testes e workflow de CI |
| D-09 | Cada chamado tem uma empresa fictícia própria, de setores variados |
| D-10 | Cada chamado tem seu próprio código, independente dos demais (sem projeto-base compartilhado) |
| D-11 | Banco H2 em memória em todos os chamados, para o usuário clonar e rodar sem instalar nada |
| D-12 | Java 25 (LTS) é a versão padrão de todos os chamados |
| D-13 | Em chamados de FEATURE, o próprio usuário escreve os testes da nova funcionalidade |
| D-14 | O link da solução é aceito de qualquer dono de repositório e pode ser editado; editar atualiza a data de conclusão |
| D-15 | O MVP inclui front-end web. Ordem: fechar a arquitetura do backend, depois prototipar as telas no Penpot, depois implementar |

## 10. Em aberto

- O que o perfil exibe exatamente. Ideias: concluídos por nível e tipo, histórico com datas e links, tempo entre iniciar e concluir, tags de conceito praticadas, perfil público compartilhável, marcos simples.
- Calibrar os critérios de nível com pessoas resolvendo os chamados (os atuais, no documento 02, seção 8, são provisórios).

## 11. Próximos documentos

1. `02-padrao-de-chamado.md`: anatomia de um repositório de chamado (o mais importante, pois toda a produção de conteúdo segue ele).
2. `03-regras-de-negocio.md`: regras numeradas (RN-01, RN-02...).
3. `04-modelo-de-dominio.md`: Usuario, Chamado, UsuarioChamado, Nivel, Tipo, Tag.

Só depois vêm arquitetura (Spring, banco, endpoints) e backlog.

## Histórico

| Data | Alteração |
|---|---|
| 2026-12-06 | Versão inicial |
| 2026-12-08 | Decisões D-09 a D-11 (empresa por chamado, código independente, H2) |
| 2026-12-08 | Decisões D-12 e D-13 (Java 25, testes de FEATURE escritos pelo usuário) |
| 2026-12-08 | Decisão D-14 (link de qualquer dono, editável) |
| 2026-12-09 | Decisão D-15 (front-end entra no MVP) |
| 2026-12-30 | Após o piloto: lista de tags definida e critérios de nível provisórios (documento 02) |
