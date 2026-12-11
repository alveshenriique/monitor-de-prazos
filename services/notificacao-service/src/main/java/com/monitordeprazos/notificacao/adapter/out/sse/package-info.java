/**
 * Canal de Server-Sent Events: a rota em que os clientes se inscrevem e o envio dos prazos novos depois do
 * commit. As duas pontas ficam no mesmo adaptador porque compartilham o registro de conexões abertas.
 */
package com.monitordeprazos.notificacao.adapter.out.sse;
