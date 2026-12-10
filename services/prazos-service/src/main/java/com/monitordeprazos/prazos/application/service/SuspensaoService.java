package com.monitordeprazos.prazos.application.service;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.application.port.in.CadastrarSuspensaoCommand;
import com.monitordeprazos.prazos.application.port.in.CadastrarSuspensaoUseCase;
import com.monitordeprazos.prazos.application.port.in.ListarSuspensoesUseCase;
import com.monitordeprazos.prazos.application.port.out.SuspensaoRepository;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastra e lista suspensões. Uma suspensão nova vale para os prazos calculados depois do cadastro;
 * os prazos já registrados não são recalculados.
 */
public class SuspensaoService implements CadastrarSuspensaoUseCase, ListarSuspensoesUseCase {

    private final SuspensaoRepository repository;
    private final Clock clock;

    public SuspensaoService(SuspensaoRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    @Transactional
    public SuspensaoCadastrada cadastrar(CadastrarSuspensaoCommand comando) {
        var suspensao = new Suspensao(comando.inicio(), comando.fim(), comando.tipo(), comando.motivo());
        var cadastrada = new SuspensaoCadastrada(
                UUID.randomUUID(), Instant.now(clock).truncatedTo(ChronoUnit.MILLIS), suspensao);
        repository.salvar(cadastrada);
        return cadastrada;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SuspensaoCadastrada> listar() {
        return repository.listar();
    }
}
