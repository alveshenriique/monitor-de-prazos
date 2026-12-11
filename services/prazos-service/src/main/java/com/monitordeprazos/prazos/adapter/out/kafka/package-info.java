/**
 * Adaptador de saída Kafka. Implementa o registro de eventos com uma outbox transacional no Postgres
 * e publica os eventos pendentes no Kafka pelo relay.
 */
package com.monitordeprazos.prazos.adapter.out.kafka;
