package com.monitordeprazos.notificacao.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "prazos_monitorados")
class PrazoMonitoradoEntity implements Persistable<UUID> {

    @Id
    @Column(name = "prazo_id")
    private UUID prazoId;

    @Column(name = "numero_processo", nullable = false, length = 25)
    private String numeroProcesso;

    @Column(name = "data_publicacao", nullable = false)
    private LocalDate dataPublicacao;

    @Column(name = "inicio_contagem", nullable = false)
    private LocalDate inicioContagem;

    @Column(name = "vencimento", nullable = false)
    private LocalDate vencimento;

    @Column(name = "dias_uteis", nullable = false)
    private int diasUteis;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dias_desconsiderados", nullable = false)
    private String diasDesconsiderados;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "recebido_em", nullable = false)
    private Instant recebidoEm;

    @Transient
    private boolean novo = true;

    protected PrazoMonitoradoEntity() {
    }

    PrazoMonitoradoEntity(UUID prazoId, String numeroProcesso, LocalDate dataPublicacao, LocalDate inicioContagem,
            LocalDate vencimento, int diasUteis, String diasDesconsiderados, UUID eventId, Instant recebidoEm) {
        this.prazoId = prazoId;
        this.numeroProcesso = numeroProcesso;
        this.dataPublicacao = dataPublicacao;
        this.inicioContagem = inicioContagem;
        this.vencimento = vencimento;
        this.diasUteis = diasUteis;
        this.diasDesconsiderados = diasDesconsiderados;
        this.eventId = eventId;
        this.recebidoEm = recebidoEm;
    }

    @Override
    public UUID getId() {
        return prazoId;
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

    String getNumeroProcesso() {
        return numeroProcesso;
    }

    LocalDate getDataPublicacao() {
        return dataPublicacao;
    }

    LocalDate getInicioContagem() {
        return inicioContagem;
    }

    LocalDate getVencimento() {
        return vencimento;
    }

    int getDiasUteis() {
        return diasUteis;
    }

    String getDiasDesconsiderados() {
        return diasDesconsiderados;
    }

    UUID getEventId() {
        return eventId;
    }

    Instant getRecebidoEm() {
        return recebidoEm;
    }
}
