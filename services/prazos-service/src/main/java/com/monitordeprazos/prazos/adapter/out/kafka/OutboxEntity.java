package com.monitordeprazos.prazos.adapter.out.kafka;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "outbox")
class OutboxEntity implements Persistable<UUID> {

    static final int TAMANHO_MAXIMO_DO_ERRO = 2000;

    @Id
    private UUID id;

    @Column(name = "tipo_agregado", nullable = false, length = 100)
    private String tipoAgregado;

    @Column(name = "id_agregado", nullable = false, length = 100)
    private String idAgregado;

    @Column(name = "tipo_evento", nullable = false, length = 100)
    private String tipoEvento;

    @Column(name = "versao_evento", nullable = false)
    private int versaoEvento;

    @Column(name = "chave_particao", nullable = false, length = 255)
    private String chaveParticao;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false)
    private String payload;

    @Column(name = "ocorrido_em", nullable = false)
    private Instant ocorridoEm;

    @Column(name = "sequencia", insertable = false, updatable = false)
    private Long sequencia;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusOutbox status;

    @Column(name = "publicado_em")
    private Instant publicadoEm;

    @Column(name = "tentativas", nullable = false)
    private int tentativas;

    @Column(name = "proxima_tentativa_em")
    private Instant proximaTentativaEm;

    @Column(name = "ultimo_erro", length = TAMANHO_MAXIMO_DO_ERRO)
    private String ultimoErro;

    @Column(name = "falhou_em")
    private Instant falhouEm;

    @Transient
    private boolean novo = true;

    protected OutboxEntity() {
    }

    OutboxEntity(UUID id, String tipoAgregado, String idAgregado, String tipoEvento, int versaoEvento,
            String chaveParticao, String payload, Instant ocorridoEm) {
        this.id = id;
        this.tipoAgregado = tipoAgregado;
        this.idAgregado = idAgregado;
        this.tipoEvento = tipoEvento;
        this.versaoEvento = versaoEvento;
        this.chaveParticao = chaveParticao;
        this.payload = payload;
        this.ocorridoEm = ocorridoEm;
        this.status = StatusOutbox.PENDENTE;
        this.tentativas = 0;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return novo;
    }

    @PostLoad
    @PostPersist
    void marcarComoPersistido() {
        novo = false;
    }

    void marcarPublicada(Instant agora) {
        status = StatusOutbox.PUBLICADO;
        publicadoEm = agora;
        proximaTentativaEm = null;
    }

    /**
     * Registra uma tentativa que falhou. Ao atingir o limite a linha passa a FALHA e sai da fila;
     * antes disso fica pendente até {@code proximaTentativa}.
     *
     * @return {@code true} se a falha passou a ser definitiva
     */
    boolean registrarFalha(String erro, Instant agora, Instant proximaTentativa, int limiteDeTentativas) {
        tentativas++;
        ultimoErro = erro.length() > TAMANHO_MAXIMO_DO_ERRO ? erro.substring(0, TAMANHO_MAXIMO_DO_ERRO) : erro;
        if (tentativas >= limiteDeTentativas) {
            status = StatusOutbox.FALHA;
            falhouEm = agora;
            proximaTentativaEm = null;
            return true;
        }
        proximaTentativaEm = proximaTentativa;
        return false;
    }

    String getTipoAgregado() {
        return tipoAgregado;
    }

    String getIdAgregado() {
        return idAgregado;
    }

    String getTipoEvento() {
        return tipoEvento;
    }

    int getVersaoEvento() {
        return versaoEvento;
    }

    String getChaveParticao() {
        return chaveParticao;
    }

    String getPayload() {
        return payload;
    }

    Instant getOcorridoEm() {
        return ocorridoEm;
    }

    StatusOutbox getStatus() {
        return status;
    }

    int getTentativas() {
        return tentativas;
    }
}
