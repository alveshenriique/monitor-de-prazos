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
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "suspensoes")
class SuspensaoEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "inicio", nullable = false)
    private LocalDate inicio;

    @Column(name = "fim", nullable = false)
    private LocalDate fim;

    @Column(name = "tipo", nullable = false, length = 30)
    private String tipo;

    @Column(name = "motivo", nullable = false, length = 500)
    private String motivo;

    @Column(name = "cadastrada_em", nullable = false)
    private Instant cadastradaEm;

    @Transient
    private boolean novo = true;

    protected SuspensaoEntity() {
    }

    SuspensaoEntity(UUID id, LocalDate inicio, LocalDate fim, String tipo, String motivo, Instant cadastradaEm) {
        this.id = id;
        this.inicio = inicio;
        this.fim = fim;
        this.tipo = tipo;
        this.motivo = motivo;
        this.cadastradaEm = cadastradaEm;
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

    LocalDate getInicio() {
        return inicio;
    }

    LocalDate getFim() {
        return fim;
    }

    String getTipo() {
        return tipo;
    }

    String getMotivo() {
        return motivo;
    }

    Instant getCadastradaEm() {
        return cadastradaEm;
    }
}
