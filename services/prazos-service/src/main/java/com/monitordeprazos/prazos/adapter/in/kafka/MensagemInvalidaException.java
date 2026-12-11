package com.monitordeprazos.prazos.adapter.in.kafka;

/**
 * Mensagem que não segue o envelope ou o contrato de PublicacaoRecebida. Reprocessar não adianta:
 * a mensagem vai direto para a DLT.
 */
class MensagemInvalidaException extends RuntimeException {

    MensagemInvalidaException(String mensagem) {
        super(mensagem);
    }

    MensagemInvalidaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
