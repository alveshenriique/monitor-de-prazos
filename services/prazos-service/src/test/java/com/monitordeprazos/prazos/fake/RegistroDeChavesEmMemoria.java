package com.monitordeprazos.prazos.fake;

import com.monitordeprazos.prazos.application.port.out.RegistroDeChaves;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RegistroDeChavesEmMemoria implements RegistroDeChaves {

    private final Map<String, UUID> chaves = new ConcurrentHashMap<>();
    private Runnable antesDeReservar = () -> {
    };

    @Override
    public Optional<UUID> prazoDaChave(String chave) {
        return Optional.ofNullable(chaves.get(chave));
    }

    @Override
    public boolean reservar(String chave, UUID prazoId) {
        antesDeReservar.run();
        return chaves.putIfAbsent(chave, prazoId) == null;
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

    public Map<String, UUID> todas() {
        return Map.copyOf(chaves);
    }

    public void limpar() {
        chaves.clear();
    }
}
