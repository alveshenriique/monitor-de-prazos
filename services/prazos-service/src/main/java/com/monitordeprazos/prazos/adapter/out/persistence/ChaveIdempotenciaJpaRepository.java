package com.monitordeprazos.prazos.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ChaveIdempotenciaJpaRepository extends JpaRepository<ChaveIdempotenciaEntity, String> {

    @Query("select c.prazoId from ChaveIdempotenciaEntity c where c.chave = :chave")
    Optional<UUID> buscarPrazoId(@Param("chave") String chave);

    /**
     * Insere a chave se ela ainda não existe e devolve o número de linhas inseridas. Se outra transação
     * inseriu a mesma chave e ainda não terminou, o Postgres espera o desfecho dela: devolve zero se ela
     * confirmar e insere se ela desfizer. A transação atual continua válida nos dois casos.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into chaves_idempotencia (chave, prazo_id, registrada_em)
            values (:chave, :prazoId, now())
            on conflict (chave) do nothing
            """)
    int reservar(@Param("chave") String chave, @Param("prazoId") UUID prazoId);
}
