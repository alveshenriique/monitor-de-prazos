package com.monitordeprazos.prazos.domain.model;

/**
 * Efeito de uma suspensão cadastrada sobre o prazo.
 */
public enum TipoSuspensao {

    /**
     * Feriado local ou portaria do tribunal: o dia sai da contagem, sem impedir a publicação. CPC, art. 216.
     */
    SUSPENSAO_DE_PRAZO(MotivoDesconsideracao.SUSPENSAO_DE_PRAZO),

    /**
     * Indisponibilidade do sistema ou expediente reduzido: só prorroga o início ou o vencimento que cair no dia.
     * CPC, art. 224, § 1º, e Resolução CNJ 185/2013.
     */
    EXPEDIENTE_ALTERADO(MotivoDesconsideracao.EXPEDIENTE_ALTERADO);

    private final MotivoDesconsideracao motivo;

    TipoSuspensao(MotivoDesconsideracao motivo) {
        this.motivo = motivo;
    }

    public MotivoDesconsideracao motivo() {
        return motivo;
    }
}
