package com.monitordeprazos.notificacao.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EventoProcessadoJpaRepository extends JpaRepository<EventoProcessadoEntity, UUID> {

    /**
     * Insere o evento se ele ainda não foi registrado e devolve o número de linhas inseridas. Se outra
     * transação inseriu o mesmo evento e ainda não terminou, o Postgres espera o desfecho dela: devolve zero
     * se ela confirmar e insere se ela desfizer. A transação atual continua válida nos dois casos.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into eventos_processados (event_id, tipo_evento, ocorrido_em, processado_em)
            values (:eventId, :tipoEvento, :ocorridoEm, :processadoEm)
            on conflict (event_id) do nothing
            """)
    int registrar(@Param("eventId") UUID eventId, @Param("tipoEvento") String tipoEvento,
            @Param("ocorridoEm") Instant ocorridoEm, @Param("processadoEm") Instant processadoEm);
}
