package com.monitordeprazos.notificacao.application.port.in;

import com.monitordeprazos.notificacao.application.port.Pagina;
import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;

public interface ConsultarPrazosMonitoradosUseCase {

    /**
     * Prazos monitorados em ordem de vencimento, do mais próximo ao mais distante, com a urgência de hoje,
     * restritos pelos filtros informados.
     */
    Pagina<PrazoComUrgencia> listar(FiltroDePrazos filtro, PaginaSolicitada pagina);
}
