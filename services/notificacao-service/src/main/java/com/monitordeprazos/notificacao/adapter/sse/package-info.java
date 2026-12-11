/**
 * Adaptador de entrada e de saída do Server-Sent Events: a rota em que os clientes se inscrevem e o envio dos
 * prazos novos depois do commit. É a única exceção à divisão entre adapter.in e adapter.out, declarada no
 * ArquiteturaTest, porque a inscrição e o envio compartilham a mesma conexão.
 */
package com.monitordeprazos.notificacao.adapter.sse;
