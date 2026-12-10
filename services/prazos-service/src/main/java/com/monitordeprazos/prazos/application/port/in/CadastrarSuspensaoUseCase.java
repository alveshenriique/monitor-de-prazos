package com.monitordeprazos.prazos.application.port.in;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;

public interface CadastrarSuspensaoUseCase {

    SuspensaoCadastrada cadastrar(CadastrarSuspensaoCommand comando);
}
