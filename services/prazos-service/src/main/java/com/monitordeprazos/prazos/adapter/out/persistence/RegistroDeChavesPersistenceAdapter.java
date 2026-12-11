package com.monitordeprazos.prazos.adapter.out.persistence;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.out.ChaveRegistrada;
import com.monitordeprazos.prazos.application.port.out.RegistroDeChaves;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class RegistroDeChavesPersistenceAdapter implements RegistroDeChaves {

    private final ChaveIdempotenciaJpaRepository repository;

    RegistroDeChavesPersistenceAdapter(ChaveIdempotenciaJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ChaveRegistrada> buscar(Canal canal, String chave) {
        return repository.buscar(canal.name(), chave);
    }

    @Override
    public boolean reservar(Canal canal, String chave, String hashDoConteudo, UUID prazoId) {
        return repository.reservar(canal.name(), chave, hashDoConteudo, prazoId) == 1;
    }
}
