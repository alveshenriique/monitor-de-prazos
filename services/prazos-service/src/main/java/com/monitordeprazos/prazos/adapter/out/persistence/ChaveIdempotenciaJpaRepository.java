package com.monitordeprazos.prazos.adapter.out.persistence;

import com.monitordeprazos.prazos.application.port.out.ChaveRegistrada;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ChaveIdempotenciaJpaRepository extends JpaRepository<ChaveIdempotenciaEntity, ChaveIdempotenciaId> {

    @Query("""
            select new com.monitordeprazos.prazos.application.port.out.ChaveRegistrada(c.prazoId, c.hashConteudo)
            from ChaveIdempotenciaEntity c
            where c.id.canal = :canal and c.id.chave = :chave
            """)
    Optional<ChaveRegistrada> buscar(@Param("canal") String canal, @Param("chave") String chave);

    /**
     * Insere a chave se ela ainda não existe no canal e devolve o número de linhas inseridas. Se outra
     * transação inseriu a mesma chave e ainda não terminou, o Postgres espera o desfecho dela: devolve zero
     * se ela confirmar e insere se ela desfizer. A transação atual continua válida nos dois casos.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into chaves_idempotencia (canal, chave, hash_conteudo, prazo_id, registrada_em)
            values (:canal, :chave, :hash, :prazoId, now())
            on conflict (canal, chave) do nothing
            """)
    int reservar(@Param("canal") String canal, @Param("chave") String chave, @Param("hash") String hash,
            @Param("prazoId") UUID prazoId);
}
