package com.monitordeprazos.prazos.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * Corpo de POST /api/publicacoes. Campos ausentes geram 400; valores que violam regra de negócio,
 * como número CNJ inválido ou prazo zero, geram 422.
 */
record RegistrarPublicacaoRequest(
        @Schema(example = "0001234-03.2026.8.26.0100") @NotBlank String numeroProcesso,
        @Schema(example = "2026-03-09") @NotNull LocalDate dataDisponibilizacao,
        @Schema(example = "15") @NotNull Integer prazoEmDias) {
}
