package com.monitordeprazos.prazos;

import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Aplica as migrações até a V2 num schema separado, grava uma chave no formato antigo e confere
 * o que a V3 faz com ela.
 */
class MigracaoV3Test extends TesteDeIntegracao {

    private static final String SCHEMA = "migracao_v3";

    private final DataSource dataSource;
    private final JdbcClient jdbc;

    MigracaoV3Test(DataSource dataSource, JdbcClient jdbc) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
    }

    @AfterEach
    void removerSchema() {
        jdbc.sql("drop schema if exists " + SCHEMA + " cascade").update();
    }

    @Test
    void chaveAntigaValeNosDoisCanaisComOHashCalculadoComoNoJava() {
        migrarAte("2");
        UUID prazoId = UUID.randomUUID();
        jdbc.sql("""
                insert into %s.prazos (id, numero_processo, data_disponibilizacao, data_publicacao, inicio_contagem,
                    vencimento, dias_uteis, dias_desconsiderados, registrado_em)
                values (?, '0001234-03.2026.8.26.0100', date '2026-03-09', date '2026-03-10', date '2026-03-11',
                    date '2026-03-31', 15, '[]'::jsonb, now())
                """.formatted(SCHEMA)).param(prazoId).update();
        jdbc.sql("insert into %s.chaves_idempotencia (chave, prazo_id, registrada_em) values ('antiga', ?, now())"
                .formatted(SCHEMA)).param(prazoId).update();

        migrarAte("3");

        String hashDoJava = new RegistrarPublicacaoCommand(Canal.API, "antiga", "0001234-03.2026.8.26.0100",
                LocalDate.of(2026, 3, 9), 15).hashDoConteudo();
        List<Map<String, Object>> chaves = jdbc.sql("""
                select canal, chave, hash_conteudo, prazo_id from %s.chaves_idempotencia order by canal
                """.formatted(SCHEMA)).query().listOfRows();
        assertThat(chaves).containsExactly(
                Map.of("canal", "API", "chave", "antiga", "hash_conteudo", hashDoJava, "prazo_id", prazoId),
                Map.of("canal", "KAFKA", "chave", "antiga", "hash_conteudo", hashDoJava, "prazo_id", prazoId));
    }

    private void migrarAte(String versao) {
        Flyway.configure()
                .dataSource(dataSource)
                .schemas(SCHEMA)
                .locations("classpath:db/migration")
                .target(versao)
                .load()
                .migrate();
    }
}
