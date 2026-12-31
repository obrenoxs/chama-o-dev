-- Tickets 1 to 9 are the pilot (chamaodev-chamados); 10 only tests that inactive ones stay hidden
INSERT INTO tag (name) VALUES
    ('jpa'), ('transacoes'), ('testes-unitarios'), ('paginacao'), ('consultas'),
    ('rest'), ('validacao'), ('tratamento-de-excecoes'), ('regras-de-negocio'),
    ('calculos-financeiros'), ('bigdecimal'), ('n-mais-1'), ('autorizacao'),
    ('autenticacao'), ('testes-de-integracao'), ('concorrencia'),
    ('maquina-de-estados'), ('status-http'), ('datas-e-horas'), ('streams'),
    ('refatoracao'), ('dto'), ('relacionamentos')
    ON CONFLICT (name) DO NOTHING;

INSERT INTO ticket (id, title, short_description, type, difficulty, template_repository_url, active) VALUES
    (1, 'Estorno de pedido não devolve o estoque',
    'Pedidos cancelados deixam o estoque incorreto.',
    'BUG', 'EASY', 'https://github.com/chamaodev-chamados/chamado-001-estorno-de-pedido', TRUE),
    (2, 'Mensalidade aparece como vencida no próprio dia do vencimento',
    'Alunos em dia são barrados na catraca antes de o prazo acabar.',
    'BUG', 'EASY', 'https://github.com/chamaodev-chamados/chamado-002-mensalidade-vencida', TRUE),
    (3, 'Cadastro de leitor aceita e-mail e CPF inválidos',
    'Validar os dados do leitor e devolver um erro padronizado.',
    'FEATURE', 'EASY', 'https://github.com/chamaodev-chamados/chamado-003-cadastro-de-leitor', TRUE),
    (4, 'Agendamento de consultas sem conflito de horário',
    'A recepção precisa marcar consultas sem colocar o veterinário em dois atendimentos ao mesmo tempo.',
    'FEATURE', 'MEDIUM', 'https://github.com/chamaodev-chamados/chamado-004-agendamento-de-consultas', TRUE),
    (5, 'Cupom e frete com centavos de diferença',
    'Em alguns pedidos, os valores cobrados não batem com a conta do financeiro.',
    'BUG', 'MEDIUM', 'https://github.com/chamaodev-chamados/chamado-005-cupom-e-frete', TRUE),
    (6, 'Listagem de turmas demora para carregar',
    'A tela de turmas ficou lenta à medida que a escola cresceu.',
    'BUG', 'MEDIUM', 'https://github.com/chamaodev-chamados/chamado-006-listagem-de-turmas', TRUE),
    (7, 'Fluxo da locação - retirada, devolução e multa por atraso',
    'O sistema só faz reservas; falta controlar o resto da locação.',
    'FEATURE', 'HARD', 'https://github.com/chamaodev-chamados/chamado-007-fluxo-de-locacao', TRUE),
    (8, 'Saldo não bate depois de transferências ao mesmo tempo',
    'Operações simultâneas deixam saldos e extratos inconsistentes.',
    'BUG', 'HARD', 'https://github.com/chamaodev-chamados/chamado-008-saldo-de-transferencias', TRUE),
    (9, 'Faixa de comissão por volume e área do vendedor',
    'Unificar o cálculo de comissão, criar um desconto por volume e a área do vendedor.',
    'FEATURE', 'HARD', 'https://github.com/chamaodev-chamados/chamado-009-comissao-e-area-do-vendedor', TRUE),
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
    (2, 'datas-e-horas'), (2, 'testes-unitarios'),
    (3, 'validacao'), (3, 'dto'), (3, 'status-http'), (3, 'tratamento-de-excecoes'),
    (4, 'regras-de-negocio'), (4, 'consultas'), (4, 'testes-de-integracao'),
    (5, 'bigdecimal'), (5, 'calculos-financeiros'), (5, 'testes-unitarios'),
    (6, 'n-mais-1'), (6, 'jpa'), (6, 'relacionamentos'), (6, 'paginacao'),
    (7, 'maquina-de-estados'), (7, 'regras-de-negocio'), (7, 'calculos-financeiros'),
    (8, 'concorrencia'), (8, 'transacoes'), (8, 'jpa'),
    (9, 'refatoracao'), (9, 'regras-de-negocio'), (9, 'autorizacao'),
    (10, 'refatoracao')
     ) AS v(ticket_id, tag_name)
         JOIN tag t ON t.name = v.tag_name
    ON CONFLICT DO NOTHING;