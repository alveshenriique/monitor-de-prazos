package com.monitordeprazos.notificacao.application.port.in;

import com.monitordeprazos.notificacao.application.port.Pagina;
import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import java.util.Optional;

public interface ConsultarPrazosMonitoradosUseCase {

    /**
     * Prazos monitorados em ordem de vencimento, do mais próximo ao mais distante, com a urgência de hoje.
     * Com uma urgência informada, só os prazos que têm essa urgência hoje.
     */
    Pagina<PrazoComUrgencia> listar(Optional<Urgencia> urgencia, PaginaSolicitada pagina);
}
