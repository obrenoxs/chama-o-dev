INSERT INTO tag (name) VALUES
    ('jpa'), ('transacoes'), ('testes-unitarios'), ('paginacao'), ('consultas'),
    ('rest'), ('validacao'), ('tratamento-de-excecoes'), ('regras-de-negocio'),
    ('calculos-financeiros'), ('bigdecimal'), ('n-mais-1'), ('autorizacao'),
    ('autenticacao'), ('testes-de-integracao'), ('concorrencia'),
    ('maquina-de-estados'), ('status-http'), ('datas-e-horas'), ('streams'),
    ('refatoracao')
    ON CONFLICT (name) DO NOTHING;

INSERT INTO ticket (id, title, short_description, type, difficulty, template_repository_url, active) VALUES
    (1, 'Estorno de pedido não devolve o estoque',
    'Pedidos cancelados deixam o estoque incorreto.',
    'BUG', 'EASY', 'https://github.com/chamaodev-chamados/chamado-001-estorno-de-pedido', TRUE),
    (2, 'Listar produtos com paginação',
    'A listagem de produtos precisa devolver os dados em páginas.',
    'FEATURE', 'EASY', 'https://github.com/chama-o-dev-exemplo/padaria-listagem-produtos', TRUE),
    (3, 'Cadastro aceita cliente sem e-mail',
    'O cadastro de clientes grava registros com e-mail vazio.',
    'BUG', 'EASY', 'https://github.com/chama-o-dev-exemplo/academia-cadastro-clientes', TRUE),
    (4, 'Cancelamento de reserva com taxa',
    'Reservas canceladas perto da data precisam cobrar uma taxa proporcional.',
    'FEATURE', 'MEDIUM', 'https://github.com/chama-o-dev-exemplo/pousada-cancelamento-reserva', TRUE),
    (5, 'Listagem de pedidos faz centenas de consultas',
    'A tela de pedidos demora porque cada pedido dispara consultas extras.',
    'BUG', 'MEDIUM', 'https://github.com/chama-o-dev-exemplo/restaurante-listagem-pedidos', TRUE),
    (6, 'Só o gerente aprova descontos',
    'Apenas usuários com perfil de gerente podem aprovar descontos acima de 10%.',
    'FEATURE', 'MEDIUM', 'https://github.com/chama-o-dev-exemplo/loja-aprovacao-desconto', TRUE),
    (7, 'Dois pagamentos simultâneos duplicam a cobrança',
    'Quando o cliente clica duas vezes em pagar, a cobrança é feita duas vezes.',
    'BUG', 'HARD', 'https://github.com/chama-o-dev-exemplo/ingressos-pagamento-duplicado', TRUE),
    (8, 'Fluxo de status de uma entrega',
    'Uma entrega só pode avançar por estados válidos, sem pular etapas.',
    'FEATURE', 'HARD', 'https://github.com/chama-o-dev-exemplo/logistica-status-entrega', TRUE),
    (9, 'Relatório mensal soma datas no fuso errado',
    'Vendas perto da meia-noite aparecem no mês errado no relatório.',
    'BUG', 'HARD', 'https://github.com/chama-o-dev-exemplo/farmacia-relatorio-mensal', TRUE),
    (10, 'Chamado desativado (exemplo)',
    'Existe só para testar que chamados inativos não aparecem no catálogo.',
    'BUG', 'EASY', 'https://github.com/chama-o-dev-exemplo/exemplo-desativado', FALSE)
    ON CONFLICT (id) DO UPDATE SET
    title = EXCLUDED.title,
                            short_description = EXCLUDED.short_description,
                            type = EXCLUDED.type,
                            difficulty = EXCLUDED.difficulty,
                            template_repository_url = EXCLUDED.template_repository_url,
                            active = EXCLUDED.active;

DELETE FROM ticket_tag WHERE ticket_id BETWEEN 1 AND 10;

INSERT INTO ticket_tag (ticket_id, tag_id)
SELECT v.ticket_id, t.id
FROM (VALUES
    (1, 'jpa'), (1, 'transacoes'), (1, 'testes-de-integracao'),
    (2, 'paginacao'), (2, 'consultas'), (2, 'rest'),
    (3, 'validacao'), (3, 'rest'), (3, 'tratamento-de-excecoes'),
    (4, 'regras-de-negocio'), (4, 'calculos-financeiros'), (4, 'bigdecimal'), (4, 'testes-unitarios'),
    (5, 'n-mais-1'), (5, 'jpa'), (5, 'consultas'),
    (6, 'autorizacao'), (6, 'autenticacao'), (6, 'testes-de-integracao'),
    (7, 'concorrencia'), (7, 'transacoes'), (7, 'testes-de-integracao'),
    (8, 'maquina-de-estados'), (8, 'regras-de-negocio'), (8, 'status-http'),
    (9, 'datas-e-horas'), (9, 'streams'), (9, 'testes-unitarios'),
    (10, 'refatoracao')
     ) AS v(ticket_id, tag_name)
         JOIN tag t ON t.name = v.tag_name
    ON CONFLICT DO NOTHING;