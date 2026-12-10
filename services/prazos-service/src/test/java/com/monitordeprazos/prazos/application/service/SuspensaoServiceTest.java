package com.monitordeprazos.prazos.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.application.port.in.CadastrarSuspensaoCommand;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import com.monitordeprazos.prazos.domain.model.SuspensaoInvalidaException;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import com.monitordeprazos.prazos.fake.SuspensaoRepositoryEmMemoria;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class SuspensaoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-03-09T12:00:00.123456Z");

    private final SuspensaoRepositoryEmMemoria repository = new SuspensaoRepositoryEmMemoria();
    private final SuspensaoService service = new SuspensaoService(repository, Clock.fixed(AGORA, ZoneOffset.UTC));

    @Test
    void cadastraEListaEmOrdemDeInicio() {
        SuspensaoCadastrada abril = service.cadastrar(new CadastrarSuspensaoCommand(
                LocalDate.of(2026, 4, 6), LocalDate.of(2026, 4, 7), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria 20"));
        SuspensaoCadastrada marco = service.cadastrar(new CadastrarSuspensaoCommand(
                LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 16), TipoSuspensao.EXPEDIENTE_ALTERADO, "Queda"));

        assertThat(service.listar()).containsExactly(marco, abril);
        assertThat(abril.cadastradaEm()).isEqualTo(Instant.parse("2026-03-09T12:00:00.123Z"));
        assertThat(abril.suspensao()).isEqualTo(new Suspensao(
                LocalDate.of(2026, 4, 6), LocalDate.of(2026, 4, 7), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria 20"));
    }

    @Test
    void periodoInvalidoNaoECadastrado() {
        assertThatThrownBy(() -> service.cadastrar(new CadastrarSuspensaoCommand(
                LocalDate.of(2026, 4, 7), LocalDate.of(2026, 4, 6), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Invertida")))
                .isInstanceOf(SuspensaoInvalidaException.class);

        assertThat(service.listar()).isEmpty();
    }
}
