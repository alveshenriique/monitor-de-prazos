package com.monitordeprazos.notificacao.adapter.in.kafka;

/**
 * Mensagem que não segue o envelope ou o contrato de PrazoCalculado, inclusive com eventVersion
 * desconhecida. Reprocessar não adianta: a mensagem vai direto para a DLT.
 */
class MensagemInvalidaException extends RuntimeException {

    MensagemInvalidaException(String mensagem) {
        super(mensagem);
    }

    MensagemInvalidaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
