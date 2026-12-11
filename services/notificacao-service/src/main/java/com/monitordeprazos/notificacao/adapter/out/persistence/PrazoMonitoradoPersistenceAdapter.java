package com.monitordeprazos.notificacao.adapter.out.persistence;

import com.monitordeprazos.notificacao.application.port.Pagina;
import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.out.PrazoMonitoradoRepository;
import com.monitordeprazos.notificacao.domain.model.FaixaDeVencimento;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
class PrazoMonitoradoPersistenceAdapter implements PrazoMonitoradoRepository {

    private static final Sort POR_VENCIMENTO = Sort.by("vencimento", "prazoId");

    /** Limites aceitos pelo tipo date do Postgres, usados quando a faixa é aberta. */
    private static final LocalDate MENOR_DATA = LocalDate.of(1, 1, 1);
    private static final LocalDate MAIOR_DATA = LocalDate.of(9999, 12, 31);

    private final PrazoMonitoradoJpaRepository repository;
    private final PrazoMonitoradoMapper mapper;

    PrazoMonitoradoPersistenceAdapter(PrazoMonitoradoJpaRepository repository, PrazoMonitoradoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void salvar(PrazoMonitorado prazo, UUID eventId, Instant recebidoEm) {
        repository.save(mapper.paraEntidade(prazo, eventId, recebidoEm));
    }

    @Override
    public boolean existe(UUID prazoId) {
        return repository.existsById(prazoId);
    }

    @Override
    public Pagina<PrazoMonitorado> listarPorVencimento(
            FaixaDeVencimento faixa, Optional<String> digitosDoProcesso, PaginaSolicitada pagina) {
        Page<PrazoMonitoradoEntity> resultado = repository.listar(
                faixa.desde().orElse(MENOR_DATA),
                faixa.ate().orElse(MAIOR_DATA),
                "%" + digitosDoProcesso.orElse("") + "%",
                PageRequest.of(pagina.numero(), pagina.tamanho(), POR_VENCIMENTO));
        return new Pagina<>(
                resultado.getContent().stream().map(mapper::paraDominio).toList(),
                pagina.numero(),
                pagina.tamanho(),
                resultado.getTotalElements());
    }
}
