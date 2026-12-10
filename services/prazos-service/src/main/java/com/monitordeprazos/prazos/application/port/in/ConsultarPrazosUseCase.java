package com.monitordeprazos.prazos.application.port.in;

import com.monitordeprazos.prazos.application.port.Pagina;
import com.monitordeprazos.prazos.application.port.PaginaSolicitada;
import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import java.util.Optional;
import java.util.UUID;

public interface ConsultarPrazosUseCase {

    Optional<PrazoRegistrado> buscarPorId(UUID id);

    /**
     * Prazos em ordem de vencimento, do mais próximo ao mais distante.
     */
    Pagina<PrazoRegistrado> listarPorVencimento(PaginaSolicitada pagina);
}
