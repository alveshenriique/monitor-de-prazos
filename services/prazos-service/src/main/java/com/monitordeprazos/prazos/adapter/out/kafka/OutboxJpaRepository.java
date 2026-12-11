package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OutboxJpaRepository extends JpaRepository<OutboxEntity, UUID> {

    /**
     * Trava e devolve um lote de linhas prontas para publicação, em ordem de ocorrência.
     *
     * <p>Uma linha está pronta quando está pendente, já passou do horário da próxima tentativa e não há
     * linha pendente anterior com a mesma chave de partição. Esta última condição preserva a ordem por
     * processo: o evento seguinte de um processo só sai depois que o anterior foi publicado ou falhou de vez,
     * inclusive com mais de um relay, porque a linha anterior travada por outro relay continua pendente.
     * {@code SKIP LOCKED} faz relays concorrentes pegarem linhas diferentes sem esperar uns pelos outros.
     */
    @Query(nativeQuery = true, value = """
            select o.* from outbox o
            where o.status = 'PENDENTE'
              and (o.proxima_tentativa_em is null or o.proxima_tentativa_em <= :agora)
              and not exists (
                  select 1 from outbox anterior
                  where anterior.status = 'PENDENTE'
                    and anterior.chave_particao = o.chave_particao
                    and (anterior.ocorrido_em, anterior.sequencia) < (o.ocorrido_em, o.sequencia))
            order by o.ocorrido_em, o.sequencia
            limit :lote
            for update of o skip locked
            """)
    List<OutboxEntity> travarProntasParaPublicacao(@Param("agora") Instant agora, @Param("lote") int lote);

    @Query("""
            select new com.monitordeprazos.prazos.adapter.out.kafka.ResumoDaOutbox(
                coalesce(sum(case when o.status = :pendente then 1L else 0L end), 0L),
                min(case when o.status = :pendente then o.ocorridoEm end),
                coalesce(sum(case when o.status = :falha then 1L else 0L end), 0L))
            from OutboxEntity o
            where o.status <> :publicado
            """)
    ResumoDaOutbox resumir(@Param("pendente") StatusOutbox pendente, @Param("falha") StatusOutbox falha,
            @Param("publicado") StatusOutbox publicado);

    default ResumoDaOutbox resumir() {
        return resumir(StatusOutbox.PENDENTE, StatusOutbox.FALHA, StatusOutbox.PUBLICADO);
    }

    @Modifying
    @Query("delete from OutboxEntity o where o.status = :publicado and o.publicadoEm < :limite")
    int apagarPublicadasAntesDe(@Param("publicado") StatusOutbox publicado, @Param("limite") Instant limite);
}
