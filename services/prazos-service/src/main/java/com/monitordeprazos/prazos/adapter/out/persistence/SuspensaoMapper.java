package com.monitordeprazos.prazos.adapter.out.persistence;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;

/**
 * Converte entre {@link SuspensaoCadastrada} e {@link SuspensaoEntity}.
 */
final class SuspensaoMapper {

    private SuspensaoMapper() {
    }

    static SuspensaoEntity paraEntidade(SuspensaoCadastrada cadastrada) {
        Suspensao suspensao = cadastrada.suspensao();
        return new SuspensaoEntity(
                cadastrada.id(),
                suspensao.inicio(),
                suspensao.fim(),
                suspensao.tipo().name(),
                suspensao.motivo(),
                cadastrada.cadastradaEm());
    }

    static Suspensao paraSuspensao(SuspensaoEntity entidade) {
        return new Suspensao(
                entidade.getInicio(), entidade.getFim(), TipoSuspensao.valueOf(entidade.getTipo()), entidade.getMotivo());
    }

    static SuspensaoCadastrada paraDominio(SuspensaoEntity entidade) {
        return new SuspensaoCadastrada(entidade.getId(), entidade.getCadastradaEm(), paraSuspensao(entidade));
    }
}
