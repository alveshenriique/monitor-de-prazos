package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

record SuspensaoResponse(UUID id, LocalDate inicio, LocalDate fim, TipoSuspensao tipo, String motivo,
        Instant cadastradaEm) {

    static SuspensaoResponse de(SuspensaoCadastrada cadastrada) {
        var suspensao = cadastrada.suspensao();
        return new SuspensaoResponse(cadastrada.id(), suspensao.inicio(), suspensao.fim(), suspensao.tipo(),
                suspensao.motivo(), cadastrada.cadastradaEm());
    }
}
