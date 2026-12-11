package com.monitordeprazos.prazos.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

    @Column(name = "publicado_em")
    private Instant publicadoEm;

    @Column(name = "tentativas", nullable = false)
    private int tentativas;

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

    Instant getPublicadoEm() {
        return publicadoEm;
    }

    int getTentativas() {
        return tentativas;
    }
}
