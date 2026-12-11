package com.monitordeprazos.notificacao.fake;

import com.monitordeprazos.notificacao.application.port.Pagina;
import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.out.PrazoMonitoradoRepository;
import com.monitordeprazos.notificacao.domain.model.FaixaDeVencimento;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PrazoMonitoradoRepositoryEmMemoria implements PrazoMonitoradoRepository {

    private final Map<UUID, PrazoMonitorado> prazos = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> eventoDoPrazo = new ConcurrentHashMap<>();

    @Override
    public void salvar(PrazoMonitorado prazo, UUID eventId, Instant recebidoEm) {
        if (prazos.putIfAbsent(prazo.prazoId(), prazo) != null) {
            throw new IllegalStateException("Prazo já monitorado: " + prazo.prazoId());
        }
        eventoDoPrazo.put(prazo.prazoId(), eventId);
    }

    @Override
    public boolean existe(UUID prazoId) {
        return prazos.containsKey(prazoId);
    }

    @Override
    public Pagina<PrazoMonitorado> listarPorVencimento(
            FaixaDeVencimento faixa, Optional<String> digitosDoProcesso, PaginaSolicitada pagina) {
        List<PrazoMonitorado> filtrados = prazos.values().stream()
                .filter(prazo -> faixa.contem(prazo.vencimento()))
                .filter(prazo -> digitosDoProcesso
                        .map(digitos -> prazo.numeroProcesso().replaceAll("[.-]", "").contains(digitos))
                        .orElse(true))
                .sorted(Comparator.comparing(PrazoMonitorado::vencimento).thenComparing(PrazoMonitorado::prazoId))
                .toList();
        List<PrazoMonitorado> itens = filtrados.stream()
                .skip(pagina.deslocamento())
                .limit(pagina.tamanho())
                .toList();
        return new Pagina<>(itens, pagina.numero(), pagina.tamanho(), filtrados.size());
    }

    public List<PrazoMonitorado> todos() {
        return List.copyOf(prazos.values());
    }

    public UUID eventoDe(UUID prazoId) {
        return eventoDoPrazo.get(prazoId);
    }
}
