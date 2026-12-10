package com.monitordeprazos.prazos.domain.model;

/**
 * Motivo pelo qual um dia não é dia útil pleno, com o efeito que ele tem sobre a publicação e a contagem.
 *
 * <p>A ordem das constantes é a precedência: quando um dia tem mais de um motivo,
 * vale o primeiro desta lista. Ela vai do motivo mais restritivo ao menos restritivo.
 */
public enum MotivoDesconsideracao {
    FIM_DE_SEMANA(Efeito.SEM_EXPEDIENTE),
    FERIADO_NACIONAL(Efeito.SEM_EXPEDIENTE),
    FERIADO_FORENSE(Efeito.SEM_EXPEDIENTE),
    RECESSO(Efeito.SUSPENDE_CONTAGEM),
    SUSPENSAO(Efeito.SEM_EXPEDIENTE);

    private enum Efeito {
        /** Não permite publicação nem conta no prazo. */
        SEM_EXPEDIENTE,
        /** Permite publicação, mas não conta no prazo. CPC, art. 220. */
        SUSPENDE_CONTAGEM
    }

    private final Efeito efeito;

    MotivoDesconsideracao(Efeito efeito) {
        this.efeito = efeito;
    }

    /**
     * Se a intimação pode se considerar publicada num dia com este motivo. Lei 11.419/2006, art. 4º, § 3º.
     */
    public boolean permitePublicacao() {
        return efeito != Efeito.SEM_EXPEDIENTE;
    }

    /**
     * Se um dia com este motivo entra na contagem quando cai entre o início e o vencimento. CPC, art. 219.
     */
    public boolean contaNoMeioDoPrazo() {
        return false;
    }
}
