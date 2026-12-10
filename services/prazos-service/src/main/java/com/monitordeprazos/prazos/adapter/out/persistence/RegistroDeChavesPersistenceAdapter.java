package com.monitordeprazos.prazos.adapter.out.persistence;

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
    public Optional<UUID> prazoDaChave(String chave) {
        return repository.buscarPrazoId(chave);
    }

    @Override
    public boolean reservar(String chave, UUID prazoId) {
        return repository.reservar(chave, prazoId) == 1;
    }
}
