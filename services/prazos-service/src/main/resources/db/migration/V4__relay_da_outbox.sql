-- Controle do relay da outbox.
-- status: PENDENTE até a confirmação do broker, PUBLICADO depois dela e FALHA quando as tentativas se esgotam.
-- sequencia: ordem de inserção, usada para desempatar eventos com o mesmo ocorrido_em.
ALTER TABLE outbox
    ADD COLUMN status varchar(20) NOT NULL DEFAULT 'PENDENTE',
    ADD COLUMN sequencia bigint GENERATED ALWAYS AS IDENTITY,
    ADD COLUMN proxima_tentativa_em timestamptz,
    ADD COLUMN ultimo_erro varchar(2000),
    ADD COLUMN falhou_em timestamptz;

UPDATE outbox SET status = 'PUBLICADO' WHERE publicado_em IS NOT NULL;

ALTER TABLE outbox
    ADD CONSTRAINT outbox_status_check CHECK (status IN ('PENDENTE', 'PUBLICADO', 'FALHA')),
    ADD CONSTRAINT outbox_publicado_em_check CHECK ((status = 'PUBLICADO') = (publicado_em IS NOT NULL)),
    ADD CONSTRAINT outbox_falhou_em_check CHECK ((status = 'FALHA') = (falhou_em IS NOT NULL));

DROP INDEX outbox_pendentes_idx;

-- Leitura dos lotes em ordem de ocorrência.
CREATE INDEX outbox_pendentes_idx ON outbox (ocorrido_em, sequencia) WHERE status = 'PENDENTE';

-- Verificação de evento anterior pendente do mesmo processo, que preserva a ordem por chave.
CREATE INDEX outbox_pendentes_por_chave_idx ON outbox (chave_particao, ocorrido_em, sequencia)
    WHERE status = 'PENDENTE';

-- Limpeza das linhas publicadas.
CREATE INDEX outbox_publicados_idx ON outbox (publicado_em) WHERE status = 'PUBLICADO';
