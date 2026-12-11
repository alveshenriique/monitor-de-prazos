package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Corpo de POST /api/suspensoes. Um período com fim antes do início gera 422.
 */
record CadastrarSuspensaoRequest(
        @Schema(example = "2026-03-11") @NotNull LocalDate inicio,
        @Schema(example = "2026-03-12") @NotNull LocalDate fim,
        @Schema(example = "SUSPENSAO_DE_PRAZO") @NotNull TipoSuspensao tipo,
        @Schema(example = "Portaria 12/2026 do TJSP") @NotBlank @Size(max = 500) String motivo) {
}
