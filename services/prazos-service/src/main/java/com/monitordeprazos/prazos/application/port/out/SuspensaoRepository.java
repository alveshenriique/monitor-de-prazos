package com.monitordeprazos.prazos.application.port.out;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import java.time.LocalDate;
import java.util.List;

public interface SuspensaoRepository {

    void salvar(SuspensaoCadastrada suspensao);

    List<SuspensaoCadastrada> listar();

    /**
     * Suspensões que têm pelo menos um dia entre {@code inicio} e {@code fim}, inclusive.
     */
    List<Suspensao> buscarQueAfetam(LocalDate inicio, LocalDate fim);
}
