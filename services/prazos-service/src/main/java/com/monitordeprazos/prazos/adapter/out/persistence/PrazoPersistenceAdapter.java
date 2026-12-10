package com.monitordeprazos.prazos.adapter.out.persistence;

import com.monitordeprazos.prazos.application.port.Pagina;
import com.monitordeprazos.prazos.application.port.PaginaSolicitada;
import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.application.port.out.PrazoRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
class PrazoPersistenceAdapter implements PrazoRepository {

    private static final Sort POR_VENCIMENTO = Sort.by("vencimento", "id");

    private final PrazoJpaRepository repository;
    private final PrazoMapper mapper;

    PrazoPersistenceAdapter(PrazoJpaRepository repository, PrazoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void salvar(PrazoRegistrado prazo) {
        repository.save(mapper.paraEntidade(prazo));
    }

    @Override
    public Optional<PrazoRegistrado> buscarPorId(UUID id) {
        return repository.findById(id).map(mapper::paraDominio);
    }

    @Override
    public Pagina<PrazoRegistrado> listarPorVencimento(PaginaSolicitada pagina) {
        Page<PrazoEntity> resultado = repository.findAll(
                PageRequest.of(pagina.numero(), pagina.tamanho(), POR_VENCIMENTO));
        return new Pagina<>(
                resultado.getContent().stream().map(mapper::paraDominio).toList(),
                pagina.numero(),
                pagina.tamanho(),
                resultado.getTotalElements());
    }
}
