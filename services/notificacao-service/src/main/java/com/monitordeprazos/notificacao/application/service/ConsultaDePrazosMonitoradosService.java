package com.monitordeprazos.notificacao.application.service;

import com.monitordeprazos.notificacao.application.port.Pagina;
import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import com.monitordeprazos.notificacao.application.port.in.ConsultarPrazosMonitoradosUseCase;
import com.monitordeprazos.notificacao.application.port.in.FiltroDePrazos;
import com.monitordeprazos.notificacao.application.port.out.PrazoMonitoradoRepository;
import com.monitordeprazos.notificacao.domain.model.FaixaDeVencimento;
import com.monitordeprazos.notificacao.domain.service.CalculadoraDeUrgencia;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista os prazos monitorados com a urgência de hoje. O filtro por urgência vira uma faixa de vencimentos,
 * e a busca pelo número do processo vai junto, então a filtragem e a paginação acontecem no banco.
 */
public class ConsultaDePrazosMonitoradosService implements ConsultarPrazosMonitoradosUseCase {

    private final PrazoMonitoradoRepository repository;
    private final CalculadoraDeUrgencia calculadoraDeUrgencia;

    public ConsultaDePrazosMonitoradosService(
            PrazoMonitoradoRepository repository, CalculadoraDeUrgencia calculadoraDeUrgencia) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.calculadoraDeUrgencia = Objects.requireNonNull(calculadoraDeUrgencia, "calculadoraDeUrgencia");
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<PrazoComUrgencia> listar(FiltroDePrazos filtro, PaginaSolicitada pagina) {
        // Um único "hoje" para a faixa e para a urgência de cada item, mesmo perto da meia-noite.
        LocalDate hoje = calculadoraDeUrgencia.hoje();
        FaixaDeVencimento faixa = filtro.urgencia().map(u -> u.faixa(hoje)).orElseGet(FaixaDeVencimento::qualquer);
        return repository.listarPorVencimento(faixa, filtro.digitosDoProcesso(), pagina).map(prazo -> PrazoComUrgencia.em(hoje, prazo));
    }
}
