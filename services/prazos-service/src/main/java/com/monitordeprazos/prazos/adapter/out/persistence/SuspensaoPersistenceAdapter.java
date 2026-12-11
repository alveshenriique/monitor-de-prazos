package com.monitordeprazos.prazos.adapter.out.persistence;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.application.port.out.SuspensaoRepository;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
class SuspensaoPersistenceAdapter implements SuspensaoRepository {

    private static final Sort POR_INICIO = Sort.by("inicio", "id");

    private final SuspensaoJpaRepository repository;

    SuspensaoPersistenceAdapter(SuspensaoJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void salvar(SuspensaoCadastrada suspensao) {
        repository.save(SuspensaoMapper.paraEntidade(suspensao));
    }

    @Override
    public List<SuspensaoCadastrada> listar() {
        return repository.findAll(POR_INICIO).stream().map(SuspensaoMapper::paraDominio).toList();
    }

    @Override
    public List<Suspensao> buscarQueAfetam(LocalDate inicio, LocalDate fim) {
        return repository.buscarQueAfetam(inicio, fim).stream().map(SuspensaoMapper::paraSuspensao).toList();
    }
}
