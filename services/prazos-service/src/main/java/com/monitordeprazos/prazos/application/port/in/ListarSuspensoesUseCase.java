package com.monitordeprazos.prazos.application.port.in;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import java.util.List;

public interface ListarSuspensoesUseCase {

    /**
     * Todas as suspensões cadastradas, em ordem de data inicial.
     */
    List<SuspensaoCadastrada> listar();
}
