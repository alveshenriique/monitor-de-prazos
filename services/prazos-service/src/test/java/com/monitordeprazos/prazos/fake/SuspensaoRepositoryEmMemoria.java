package com.monitordeprazos.prazos.fake;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.application.port.out.SuspensaoRepository;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class SuspensaoRepositoryEmMemoria implements SuspensaoRepository {

    /**
     * Período pedido numa busca, para os testes conferirem a janela usada pelo caso de uso.
     */
    public record Busca(LocalDate inicio, LocalDate fim) {
    }

    private final List<SuspensaoCadastrada> suspensoes = new CopyOnWriteArrayList<>();
    private final List<Busca> buscas = new CopyOnWriteArrayList<>();

    @Override
    public void salvar(SuspensaoCadastrada suspensao) {
        suspensoes.add(suspensao);
    }

    @Override
    public List<SuspensaoCadastrada> listar() {
        return suspensoes.stream()
                .sorted(Comparator.comparing((SuspensaoCadastrada s) -> s.suspensao().inicio())
                        .thenComparing(SuspensaoCadastrada::id))
                .toList();
    }

    @Override
    public List<Suspensao> buscarQueAfetam(LocalDate inicio, LocalDate fim) {
        buscas.add(new Busca(inicio, fim));
        return suspensoes.stream()
                .map(SuspensaoCadastrada::suspensao)
                .filter(s -> !s.inicio().isAfter(fim) && !s.fim().isBefore(inicio))
                .toList();
    }

    public List<Busca> buscas() {
        return List.copyOf(buscas);
    }

    public void limpar() {
        suspensoes.clear();
        buscas.clear();
    }
}
