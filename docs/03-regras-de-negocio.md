# Chama o Dev: Regras de Negócio

> Documento 03. Regras numeradas da plataforma. Quando surgir a dúvida "isso cabe?", a resposta está aqui ou no documento 01.
> Uma regra **Definida** já foi decidida. Uma regra **A confirmar** é proposta e precisa de validação antes de virar código.
> Regras nunca são reaproveitadas: se uma deixar de valer, ela é marcada como **Revogada**, e o número não é reutilizado.

> **Nomenclatura:** este documento usa os termos do domínio em português (chamado, usuário, `EM_ANDAMENTO`...). No código eles são em inglês; a tabela de equivalência está no documento 04, seção 2.

## 1. Usuário e autenticação

| ID | Regra | Status |
|---|---|---|
| RN-01 | O login é feito exclusivamente com GitHub (OAuth 2.0). Não existe cadastro próprio nem login com e-mail e senha. | Definida |
| RN-02 | O usuário é identificado pelo `githubId`, que não muda. `username` e avatar são atualizados a cada login, pois o usuário pode mudá-los no GitHub. | Definida |
| RN-03 | No primeiro login, o usuário é criado automaticamente, sem etapa de cadastro. | Definida |
| RN-04 | A plataforma guarda apenas dados públicos do GitHub: `githubId`, `username`, nome e avatar. O e-mail não é armazenado. | Definida |
| RN-05 | A listagem do catálogo e o perfil público são acessíveis sem login. Iniciar e concluir chamados exigem login. | Definida |
| RN-06 | Um usuário só pode alterar o estado dos seus próprios chamados. | Definida |

## 2. Catálogo de chamados

| ID | Regra | Status |
|---|---|---|
| RN-07 | Todo chamado possui: título, descrição curta, tipo (`FEATURE` ou `BUG`), nível (`FACIL`, `MEDIO` ou `DIFICIL`), tags de conceito, link do repositório template e indicador de ativo. | Definida |
| RN-08 | A listagem é feita **por nível** e é paginada. Cada item mostra título e descrição curta. | Definida |
| RN-09 | A listagem mostra apenas chamados **ativos** que estão `DISPONIVEL` para o usuário logado. Chamados que ele já iniciou ou concluiu não aparecem nela. | Definida |
| RN-10 | A listagem aceita filtro opcional por tipo. A ordenação padrão é por `id` crescente e o tamanho padrão da página é 10. | Definida |
| RN-11 | Um chamado não é excluído se algum usuário já o iniciou ou concluiu. Ele é apenas **desativado**: deixa de aparecer para novos usuários, mas continua visível no histórico de quem o iniciou ou concluiu. | Definida |

## 3. Estados do chamado (por usuário)

Estados possíveis: `DISPONIVEL`, `EM_ANDAMENTO`, `CONCLUIDO`. O estado pertence à relação usuário-chamado (`UsuarioChamado`).

| ID | Regra | Status |
|---|---|---|
| RN-12 | `DISPONIVEL` é o estado implícito: existe quando **não há** registro de `UsuarioChamado` para aquele usuário e chamado. | Definida |
| RN-13 | Existe no máximo **um** registro de `UsuarioChamado` por par (usuário, chamado). | Definida |
| RN-14 | Iniciar um chamado cria o registro com estado `EM_ANDAMENTO` e a data de início. Só é possível iniciar chamados ativos e `DISPONIVEL`. | Definida |
| RN-15 | Não há limite de chamados `EM_ANDAMENTO` ao mesmo tempo. | Definida |
| RN-16 | Só é possível concluir um chamado que esteja `EM_ANDAMENTO`. Não se conclui sem iniciar. | Definida |
| RN-17 | `CONCLUIDO` é um estado final: o chamado não pode ser reaberto nem refeito. | Definida |
| RN-18 | Não existe ação de desistir ou abandonar um chamado no MVP. | Definida |

## 4. Conclusão e link da solução

| ID | Regra | Status |
|---|---|---|
| RN-19 | Para concluir, o usuário informa o link do repositório da solução. O link é obrigatório. | Definida |
| RN-20 | O link deve ser de um repositório do GitHub no formato `https://github.com/<dono>/<repo>`. No MVP, links de Pull Request não são aceitos. | Definida |
| RN-21 | O repositório deve existir e ser **público**, o que é verificado pela API do GitHub no momento da conclusão. | Definida |
| RN-22 | O repositório deve ter sido gerado a partir do template do chamado correspondente. | Definida |
| RN-23 | ~~O dono do repositório deve ser o próprio usuário logado.~~ Qualquer dono é aceito. Se o usuário enviar um repositório que não é dele, ele só engana a si mesmo. | **Revogada** |
| RN-24 | Se a API do GitHub estiver indisponível na hora da conclusão, a conclusão é recusada com erro temporário e o usuário pode tentar de novo. Nada é salvo pela metade. | Definida |
| RN-25 | Ao concluir, a plataforma registra a data de conclusão e o link da solução. O link **pode ser editado** depois. Cada edição passa pelas mesmas validações de RN-20 a RN-22 e, se aceita, substitui o link, **atualiza a data de conclusão para o momento da edição** e reconsulta o selo de CI. A data de início nunca muda. | Definida |

## 5. Selo de CI

| ID | Regra | Status |
|---|---|---|
| RN-26 | O selo de CI reflete o resultado do último run do workflow no branch principal do repositório da solução, lido pela API do GitHub. | Definida |
| RN-27 | Valores possíveis do selo: `PASSANDO`, `FALHANDO` e `INDISPONIVEL` (sem execução ou erro na consulta). | Definida |
| RN-28 | O selo é **apenas informativo**. Ele nunca impede a conclusão. | Definida |
| RN-29 | O selo é consultado na conclusão (e a cada edição do link) e pode ser atualizado sob demanda. O último valor consultado fica salvo para não depender da API a cada visualização. | Definida |
| RN-41 | O usuário pode pedir a atualização do selo de CI de um chamado concluído. Cada chamado só pode ser atualizado uma vez por minuto. | Definida |

## 6. Perfil

| ID | Regra | Status |
|---|---|---|
| RN-30 | Cada usuário tem um perfil público acessível por link compartilhável baseado no `username` do GitHub. | Definida |
| RN-31 | O perfil mostra: total de concluídos, concluídos por nível, concluídos por tipo e tags de conceito praticadas. | Definida |
| RN-32 | O perfil mostra o histórico de concluídos, com título do chamado, nível, tipo, datas de início e conclusão, tempo entre os dois, link da solução e selo de CI. | Definida |
| RN-33 | A lista de chamados `EM_ANDAMENTO` é visível apenas para o próprio usuário. | Definida |
| RN-34 | Marcos e conquistas (ex.: "primeiro chamado difícil") **não** entram no MVP. | Definida |

## 7. Publicação de chamados

| ID | Regra | Status |
|---|---|---|
| RN-35 | Um chamado só entra no catálogo se o repositório seguir o Padrão de Chamado (documento 02), estiver marcado como template e passar no checklist de qualidade. | Definida |
| RN-36 | Os metadados do catálogo vêm do `chamado.yml` do repositório. No MVP não há leitura automática: o mantenedor copia esses metadados para o corpo do `POST /api/admin/tickets` (RN-38). | Definida |
| RN-37 | Apenas mantenedores da plataforma cadastram e desativam chamados. Usuários comuns não criam chamados. Mantenedor é quem tem o `githubId` na lista de configuração `app.admin.github-ids` (variável `ADMIN_GITHUB_IDS`; vazia = ninguém). O access token carrega essa condição no claim `roles`, decidido a cada renovação (`refresh`); por isso retirar alguém da lista só vale depois de até 15 minutos, a duração do access token. | Definida |
| RN-38 | Chamados são cadastrados por um **endpoint de administração** (`POST /api/admin/tickets`), com o `id` do `chamado.yml`; um `id` repetido é recusado (409). Não há leitura automática do `chamado.yml` no MVP. O cadastro **não** consulta o GitHub: o mantenedor segue o checklist do `docs/02` (verificar que o repositório é um template é uma melhoria futura). Um chamado é ativado ou desativado por `PATCH /api/admin/tickets/{id}/active`; desativar nunca apaga nada (RN-11). | Definida |

## 8. Dados e privacidade

| ID | Regra | Status |
|---|---|---|
| RN-39 | Datas e horas são armazenadas em UTC. | Definida |
| RN-40 | O usuário pode excluir a conta. A exclusão é **imediata e definitiva**, sem prazo de espera: apaga o `Usuario`, todos os seus `UsuarioChamado` e suas sessões (refresh tokens), e o perfil público deixa de existir. Os chamados do catálogo não são afetados, pois não são dados pessoais. Para evitar exclusão acidental, o usuário confirma digitando o próprio username (sem diferenciar maiúsculas); sem a confirmação correta nada é apagado. O cookie da sessão não é limpo por essa rota: o front-end chama em seguida `POST /api/auth/logout` e, se não chamar, o próximo `refresh` falha com 401 e limpa o cookie. O access token já emitido continua válido por até 15 minutos, mas sem efeito. A plataforma guarda só dados públicos do GitHub (RN-04); o **backup** segue a estratégia abaixo (RN-42). | Definida |
| RN-42 | **Backup e desligamento do banco (hospedagem no Railway).** Não existe backup automático. O único backup é um `pg_dump` **manual**, feito pelo mantenedor **antes** de apagar o banco no desligamento do ambiente (previsto para cerca de 5 dias depois da publicação). O arquivo fica só no computador do mantenedor (nunca no Git nem em nuvem pública) e contém apenas dados públicos do GitHub (RN-04) e o progresso dos usuários. Contas excluídas (RN-40) não estão nesse arquivo se a exclusão foi anterior ao dump; o dump é apagado em até **30 dias** depois do desligamento (prazo confirmado pelo mantenedor em 2026-12-29). | Definida |
| RN-43 | **Disponibilidade (App Sleeping).** Para controlar o custo, o serviço da API dorme quando fica sem tráfego. O primeiro acesso depois disso pode levar cerca de **1 minuto** para acordar, e a primeira resposta pode ser um erro 502; tentar de novo funciona. Isso vale também para o login. O front-end deve mostrar um estado de "acordando" e repetir a chamada, e a demonstração do projeto deve contar com isso. | Definida |

## 9. Resumo do que precisa de validação

**A confirmar:** nenhuma.
**Revogada:** RN-23.
**Em aberto (decisão futura):** nenhuma.

## Histórico

| Data | Alteração |
|---|---|
| 2026-12-08 | Versão inicial (rascunho para validação) |
| 2026-12-09 | RN-41 definida; documento fechado para o repositório |
| 2026-12-08 | Regras validadas. RN-23 revogada (qualquer dono é aceito). RN-25 alterada: o link é editável e a edição atualiza a data de conclusão |
| 2026-12-08 | RN-40 definida: exclusão de conta é definitiva (fluxo exato em aberto) |
| 2026-12-09 | RN-41: atualização do selo sob demanda, com intervalo mínimo de 1 minuto |
| 2026-12-28 | RN-40: fluxo definido (confirmação por username, exclusão imediata e definitiva, cookie limpo pelo logout do front-end); retenção de backups fica para a hospedagem |
| 2026-12-28 | RN-38 definida (endpoint de administração); RN-37 detalhada (lista de `githubId` na configuração e claim `roles`) |
| 2026-12-29 | RN-36 esclarecida: os metadados do `chamado.yml` são copiados pelo mantenedor para o endpoint de cadastro |
| 2026-12-29 | RN-42 (backup manual antes do desligamento) e RN-43 (app dorme e acorda em cerca de 1 minuto) definidas com a hospedagem no Railway |
| 2026-12-29 | RN-42: prazo de guarda do dump confirmado em 30 dias |
