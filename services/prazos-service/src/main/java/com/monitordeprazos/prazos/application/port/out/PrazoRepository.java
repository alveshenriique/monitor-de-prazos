package com.monitordeprazos.prazos.application.port.out;

import com.monitordeprazos.prazos.application.port.Pagina;
import com.monitordeprazos.prazos.application.port.PaginaSolicitada;
import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import java.util.Optional;
import java.util.UUID;

public interface PrazoRepository {

    void salvar(PrazoRegistrado prazo);

    Optional<PrazoRegistrado> buscarPorId(UUID id);

    /**
     * Prazos em ordem de vencimento e, no mesmo vencimento, de identificador, para a paginação ser estável.
     */
    Pagina<PrazoRegistrado> listarPorVencimento(PaginaSolicitada pagina);
}
