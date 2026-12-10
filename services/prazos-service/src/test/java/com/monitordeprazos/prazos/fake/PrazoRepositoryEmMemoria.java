package com.monitordeprazos.prazos.fake;

import com.monitordeprazos.prazos.application.port.Pagina;
import com.monitordeprazos.prazos.application.port.PaginaSolicitada;
import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.application.port.out.PrazoRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PrazoRepositoryEmMemoria implements PrazoRepository {

    private final Map<UUID, PrazoRegistrado> prazos = new ConcurrentHashMap<>();

    @Override
    public void salvar(PrazoRegistrado prazo) {
        if (prazos.putIfAbsent(prazo.id(), prazo) != null) {
            throw new IllegalStateException("Prazo já salvo: " + prazo.id());
        }
    }

    @Override
    public Optional<PrazoRegistrado> buscarPorId(UUID id) {
        return Optional.ofNullable(prazos.get(id));
    }

    @Override
    public Pagina<PrazoRegistrado> listarPorVencimento(PaginaSolicitada pagina) {
        List<PrazoRegistrado> ordenados = prazos.values().stream()
                .sorted(Comparator.comparing((PrazoRegistrado p) -> p.prazo().vencimento())
                        .thenComparing(PrazoRegistrado::id))
                .toList();
        List<PrazoRegistrado> itens = ordenados.stream()
                .skip(pagina.deslocamento())
                .limit(pagina.tamanho())
                .toList();
        return new Pagina<>(itens, pagina.numero(), pagina.tamanho(), ordenados.size());
    }

    public List<PrazoRegistrado> todos() {
        return List.copyOf(prazos.values());
    }

    public void limpar() {
        prazos.clear();
    }
}
