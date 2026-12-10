-- Prazos calculados. Os dias desconsiderados ficam em jsonb porque são lidos e gravados sempre junto com o prazo.
CREATE TABLE prazos (
    id                    uuid         PRIMARY KEY,
    numero_processo       varchar(25)  NOT NULL,
    data_disponibilizacao date         NOT NULL,
    data_publicacao       date         NOT NULL,
    inicio_contagem       date         NOT NULL,
    vencimento            date         NOT NULL,
    dias_uteis            integer      NOT NULL CHECK (dias_uteis > 0),
    dias_desconsiderados  jsonb        NOT NULL,
    registrado_em         timestamptz  NOT NULL
);

CREATE INDEX prazos_vencimento_idx ON prazos (vencimento, id);
CREATE INDEX prazos_numero_processo_idx ON prazos (numero_processo);

-- Suspensões cadastradas. Datas inicial e final fazem parte do período.
CREATE TABLE suspensoes (
    id            uuid          PRIMARY KEY,
    inicio        date          NOT NULL,
    fim           date          NOT NULL,
    tipo          varchar(30)   NOT NULL CHECK (tipo IN ('SUSPENSAO_DE_PRAZO', 'EXPEDIENTE_ALTERADO')),
    motivo        varchar(500)  NOT NULL,
    cadastrada_em timestamptz   NOT NULL,
    CHECK (fim >= inicio)
);

CREATE INDEX suspensoes_periodo_idx ON suspensoes (inicio, fim);

-- Chaves de idempotência já processadas. A chave primária garante uma única reserva por chave,
-- mesmo com requisições concorrentes. A chave estrangeira é verificada só no commit, para a reserva
-- poder acontecer antes da gravação do prazo na mesma transação.
CREATE TABLE chaves_idempotencia (
    chave         varchar(255)  PRIMARY KEY,
    prazo_id      uuid          NOT NULL REFERENCES prazos (id) DEFERRABLE INITIALLY DEFERRED,
    registrada_em timestamptz   NOT NULL
);

-- Eventos de integração a publicar. O relay da fase 4 lê as linhas sem publicado_em,
-- monta o envelope com id, tipo_evento, versao_evento, ocorrido_em e payload e publica com chave_particao.
CREATE TABLE outbox (
    id             uuid          PRIMARY KEY,
    tipo_agregado  varchar(100)  NOT NULL,
    id_agregado    varchar(100)  NOT NULL,
    tipo_evento    varchar(100)  NOT NULL,
    versao_evento  integer       NOT NULL,
    chave_particao varchar(255)  NOT NULL,
    payload        jsonb         NOT NULL,
    ocorrido_em    timestamptz   NOT NULL,
    publicado_em   timestamptz,
    tentativas     integer       NOT NULL DEFAULT 0
);

CREATE INDEX outbox_pendentes_idx ON outbox (ocorrido_em) WHERE publicado_em IS NULL;
