-- Chaves de idempotência separadas por canal e com o hash do conteúdo do pedido.
-- O hash é o SHA-256 em hexadecimal da forma canônica "numeroProcesso|dataDisponibilizacao|prazoEmDias",
-- a mesma de RegistrarPublicacaoCommand.conteudoCanonico().

ALTER TABLE chaves_idempotencia
    ADD COLUMN canal varchar(10),
    ADD COLUMN hash_conteudo varchar(64);

-- Até a V2 as chaves dos dois canais dividiam o mesmo espaço. O hash das chaves existentes é recalculado
-- a partir do prazo que elas geraram, que guarda os três campos do conteúdo canônico.
UPDATE chaves_idempotencia c
SET canal = 'API',
    hash_conteudo = encode(sha256(convert_to(
        p.numero_processo || '|' || to_char(p.data_disponibilizacao, 'YYYY-MM-DD') || '|' || p.dias_uteis,
        'UTF8')), 'hex')
FROM prazos p
WHERE p.id = c.prazo_id;

ALTER TABLE chaves_idempotencia DROP CONSTRAINT chaves_idempotencia_pkey;

-- Cada chave existente passa a valer nos dois canais, o que preserva o comportamento anterior:
-- um reenvio por qualquer canal continua devolvendo o prazo original.
INSERT INTO chaves_idempotencia (canal, chave, hash_conteudo, prazo_id, registrada_em)
SELECT 'KAFKA', chave, hash_conteudo, prazo_id, registrada_em
FROM chaves_idempotencia;

-- A chave estrangeira de prazo_id é adiada. Verificar agora as linhas copiadas libera o ALTER TABLE abaixo,
-- que o Postgres recusa enquanto houver verificações pendentes na transação.
SET CONSTRAINTS ALL IMMEDIATE;

ALTER TABLE chaves_idempotencia
    ALTER COLUMN canal SET NOT NULL,
    ALTER COLUMN hash_conteudo SET NOT NULL,
    ADD CONSTRAINT chaves_idempotencia_canal_check CHECK (canal IN ('API', 'KAFKA')),
    ADD CONSTRAINT chaves_idempotencia_hash_check CHECK (hash_conteudo ~ '^[0-9a-f]{64}$'),
    ADD CONSTRAINT chaves_idempotencia_pkey PRIMARY KEY (canal, chave);
