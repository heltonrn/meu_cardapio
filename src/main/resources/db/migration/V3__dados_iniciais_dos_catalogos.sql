-- =====================================================================
-- Dados iniciais dos cadastros de referencia.
--
-- Servem para a aplicacao ja nascer utilizavel. O administrador pode
-- editar, inativar e acrescentar registros pelas telas de /admin.
--
-- Este arquivo esta em UTF-8 e contem acentos e emojis; o banco precisa
-- ter a codificacao UTF8 (o padrao do PostgreSQL).
--
-- Importante: uma migracao ja aplicada NUNCA e alterada. Para mudar estes
-- dados depois, use as telas ou crie uma migracao nova.
-- =====================================================================

INSERT INTO categoria (nome, icone, criado_em, atualizado_em) VALUES
    ('Pratos e refeições',     '🍲', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Carnes',                 '🥩', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Aves',                   '🍗', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Peixes e frutos do mar', '🐟', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Massas',                 '🍝', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Saladas',                '🥗', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sopas e caldos',         '🥣', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Acompanhamentos',        '🍚', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sobremesas',             '🍰', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Bolos e tortas',         '🎂', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Doces',                  '🍬', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Bebidas',                '🥤', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sucos e vitaminas',      '🍹', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Cafés',                  '☕', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Molhos',                 '🥫', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Temperos e condimentos', '🌿', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Conservas e pastas',     '🫙', LOCALTIMESTAMP, LOCALTIMESTAMP);

INSERT INTO caracteristica_alimentar (nome, criado_em, atualizado_em) VALUES
    ('Vegana',      LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Vegetariana', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sem glúten',  LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sem lactose', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Diet',        LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Light',       LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Low carb',    LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sem açúcar',  LOCALTIMESTAMP, LOCALTIMESTAMP);

INSERT INTO ocasiao (nome, ordem, criado_em, atualizado_em) VALUES
    ('Café da manhã', 10, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Almoço',        20, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Lanche',        30, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Jantar',        40, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Festa',         50, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Churrasco',     60, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Natal',         70, LOCALTIMESTAMP, LOCALTIMESTAMP);

INSERT INTO unidade_medida (nome, abreviacao, criado_em, atualizado_em) VALUES
    ('Grama',           'g',      LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Quilograma',      'kg',     LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Mililitro',       'ml',     LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Litro',           'l',      LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Unidade',         'un',     LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Xícara',          'xíc.',   LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Colher de sopa',  'c. sopa', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Colher de chá',   'c. chá', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Pitada',          'pitada', LOCALTIMESTAMP, LOCALTIMESTAMP);

INSERT INTO ingrediente (nome, criado_em, atualizado_em) VALUES
    ('Farinha de trigo', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Leite integral',   LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Leite desnatado',  LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Ovo',              LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Açúcar refinado',  LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Açúcar mascavo',   LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Sal',              LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Fermento químico', LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Manteiga',         LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('Azeite de oliva',  LOCALTIMESTAMP, LOCALTIMESTAMP);
