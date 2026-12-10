package com.monitordeprazos.prazos.application.service;

import com.monitordeprazos.prazos.application.port.Pagina;
import com.monitordeprazos.prazos.application.port.PaginaSolicitada;
import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.application.port.in.ConsultarPrazosUseCase;
import com.monitordeprazos.prazos.application.port.out.PrazoRepository;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class ConsultaDePrazosService implements ConsultarPrazosUseCase {

    private final PrazoRepository repository;

    public ConsultaDePrazosService(PrazoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PrazoRegistrado> buscarPorId(UUID id) {
        return repository.buscarPorId(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<PrazoRegistrado> listarPorVencimento(PaginaSolicitada pagina) {
        return repository.listarPorVencimento(pagina);
    }
}
