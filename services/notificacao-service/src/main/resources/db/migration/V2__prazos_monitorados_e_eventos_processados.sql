-- Eventos já processados pelo consumidor. A chave primária descarta a segunda entrega do mesmo eventId,
-- mesmo quando duas transações tentam registrá-lo ao mesmo tempo.
CREATE TABLE eventos_processados (
    event_id      uuid          PRIMARY KEY,
    tipo_evento   varchar(100)  NOT NULL,
    ocorrido_em   timestamptz   NOT NULL,
    processado_em timestamptz   NOT NULL
);

-- Prazos acompanhados até o vencimento, um por prazo do prazos-service. A urgência não é gravada porque
-- muda a cada dia: é calculada na leitura a partir do vencimento. Os dias desconsiderados ficam em jsonb
-- porque são lidos e gravados sempre junto com o prazo.
CREATE TABLE prazos_monitorados (
    prazo_id             uuid         PRIMARY KEY,
    numero_processo      varchar(25)  NOT NULL,
    data_publicacao      date         NOT NULL,
    inicio_contagem      date         NOT NULL,
    vencimento           date         NOT NULL,
    dias_uteis           integer      NOT NULL CHECK (dias_uteis > 0),
    dias_desconsiderados jsonb        NOT NULL CHECK (jsonb_typeof(dias_desconsiderados) = 'array'),
    event_id             uuid         NOT NULL UNIQUE REFERENCES eventos_processados (event_id),
    recebido_em          timestamptz  NOT NULL,
    CHECK (inicio_contagem >= data_publicacao),
    CHECK (vencimento >= inicio_contagem)
);

-- Atende a listagem por vencimento, com ou sem faixa de urgência, na ordem estável da paginação.
CREATE INDEX prazos_monitorados_vencimento_idx ON prazos_monitorados (vencimento, prazo_id);
