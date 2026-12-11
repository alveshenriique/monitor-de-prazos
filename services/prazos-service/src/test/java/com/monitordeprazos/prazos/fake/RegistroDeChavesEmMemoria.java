package com.monitordeprazos.prazos.fake;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.out.ChaveRegistrada;
import com.monitordeprazos.prazos.application.port.out.RegistroDeChaves;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RegistroDeChavesEmMemoria implements RegistroDeChaves {

    public record Chave(Canal canal, String chave) {
    }

    private final Map<Chave, ChaveRegistrada> chaves = new ConcurrentHashMap<>();
    private Runnable antesDeReservar = () -> {
    };

    @Override
    public Optional<ChaveRegistrada> buscar(Canal canal, String chave) {
        return Optional.ofNullable(chaves.get(new Chave(canal, chave)));
    }

    @Override
    public boolean reservar(Canal canal, String chave, String hashDoConteudo, UUID prazoId) {
        antesDeReservar.run();
        return chaves.putIfAbsent(new Chave(canal, chave), new ChaveRegistrada(prazoId, hashDoConteudo)) == null;
    }

    /**
     * Executa uma ação logo antes da próxima reserva, para simular uma requisição concorrente
     * que grava a mesma chave entre a consulta inicial e a reserva.
     */
    public void antesDaProximaReserva(Runnable acao) {
        antesDeReservar = () -> {
            antesDeReservar = () -> {
            };
            acao.run();
        };
    }

    public Map<Chave, ChaveRegistrada> todas() {
        return Map.copyOf(chaves);
    }

    public void limpar() {
        chaves.clear();
    }
}
