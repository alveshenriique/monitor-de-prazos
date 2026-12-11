package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoUseCase;
import com.monitordeprazos.prazos.application.port.in.ResultadoDoRegistro;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/publicacoes")
@Tag(name = "Publicações", description = "Registro de publicações e cálculo do prazo")
class PublicacaoController {

    static final String CABECALHO_IDEMPOTENCIA = "Idempotency-Key";

    private final RegistrarPublicacaoUseCase registrarPublicacao;

    PublicacaoController(RegistrarPublicacaoUseCase registrarPublicacao) {
        this.registrarPublicacao = registrarPublicacao;
    }

    @PostMapping
    @Operation(summary = "Registra uma publicação e calcula o prazo",
            description = "Repetir a requisição com a mesma Idempotency-Key e o mesmo conteúdo devolve o prazo já "
                    + "calculado, sem recalcular. A mesma chave com outro conteúdo responde 422.")
    @ApiResponse(responseCode = "201", description = "Prazo calculado e registrado")
    @ApiResponse(responseCode = "200", description = "Chave já processada; devolve o prazo existente")
    @ApiResponse(responseCode = "400", description = "Requisição malformada ou sem Idempotency-Key")
    @ApiResponse(responseCode = "422",
            description = "Violação de regra de negócio, ou Idempotency-Key já usada com outro conteúdo")
    ResponseEntity<PrazoResponse> registrar(
            @Parameter(description = "Identifica o pedido entre reenvios. De 1 a 255 caracteres.", required = true)
            @RequestHeader(name = CABECALHO_IDEMPOTENCIA, required = false) String chave,
            @Valid @RequestBody RegistrarPublicacaoRequest corpo) {
        var comando = new RegistrarPublicacaoCommand(Canal.API, validar(chave),
                corpo.numeroProcesso(), corpo.dataDisponibilizacao(), corpo.prazoEmDias());
        return switch (registrarPublicacao.registrar(comando)) {
            case ResultadoDoRegistro.Novo(var prazo) -> ResponseEntity
                    .created(URI.create("/api/prazos/" + prazo.id()))
                    .body(PrazoResponse.de(prazo));
            case ResultadoDoRegistro.Repetido(var prazo) -> ResponseEntity.ok(PrazoResponse.de(prazo));
            case ResultadoDoRegistro.ChaveReutilizada ignorado ->
                    throw new ChaveDeIdempotenciaReutilizadaException(chave);
        };
    }

    private static String validar(String chave) {
        if (chave == null || chave.isBlank()) {
            throw new ChaveDeIdempotenciaInvalidaException(
                    "O cabeçalho %s é obrigatório.".formatted(CABECALHO_IDEMPOTENCIA));
        }
        if (chave.length() > RegistrarPublicacaoCommand.TAMANHO_MAXIMO_DA_CHAVE) {
            throw new ChaveDeIdempotenciaInvalidaException("O cabeçalho %s deve ter no máximo %d caracteres."
                    .formatted(CABECALHO_IDEMPOTENCIA, RegistrarPublicacaoCommand.TAMANHO_MAXIMO_DA_CHAVE));
        }
        return chave;
    }
}
