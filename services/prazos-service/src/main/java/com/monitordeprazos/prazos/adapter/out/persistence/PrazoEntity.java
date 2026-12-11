package com.monitordeprazos.prazos.adapter.out.persistence;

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
@Table(name = "prazos")
class PrazoEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "numero_processo", nullable = false, length = 25)
    private String numeroProcesso;

    @Column(name = "data_disponibilizacao", nullable = false)
    private LocalDate dataDisponibilizacao;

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

    @Column(name = "registrado_em", nullable = false)
    private Instant registradoEm;

    @Transient
    private boolean novo = true;

    protected PrazoEntity() {
    }

    PrazoEntity(UUID id, String numeroProcesso, LocalDate dataDisponibilizacao, LocalDate dataPublicacao,
            LocalDate inicioContagem, LocalDate vencimento, int diasUteis, String diasDesconsiderados,
            Instant registradoEm) {
        this.id = id;
        this.numeroProcesso = numeroProcesso;
        this.dataDisponibilizacao = dataDisponibilizacao;
        this.dataPublicacao = dataPublicacao;
        this.inicioContagem = inicioContagem;
        this.vencimento = vencimento;
        this.diasUteis = diasUteis;
        this.diasDesconsiderados = diasDesconsiderados;
        this.registradoEm = registradoEm;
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

    String getNumeroProcesso() {
        return numeroProcesso;
    }

    LocalDate getDataDisponibilizacao() {
        return dataDisponibilizacao;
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

    Instant getRegistradoEm() {
        return registradoEm;
    }
}
