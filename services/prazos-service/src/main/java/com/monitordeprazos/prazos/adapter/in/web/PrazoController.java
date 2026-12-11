package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.application.port.PaginaSolicitada;
import com.monitordeprazos.prazos.application.port.in.ConsultarPrazosUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prazos")
@Tag(name = "Prazos", description = "Consulta dos prazos calculados")
class PrazoController {

    private final ConsultarPrazosUseCase consultarPrazos;

    PrazoController(ConsultarPrazosUseCase consultarPrazos) {
        this.consultarPrazos = consultarPrazos;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um prazo pelo id")
    PrazoResponse buscar(@PathVariable UUID id) {
        return consultarPrazos.buscarPorId(id)
                .map(PrazoResponse::de)
                .orElseThrow(() -> new PrazoNaoEncontradoException(id));
    }

    @GetMapping
    @Operation(summary = "Lista os prazos em ordem de vencimento",
            description = "A primeira página é a de número zero. O tamanho vai de 1 a 100.")
    PaginaResponse<PrazoResponse> listar(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(PaginaSolicitada.TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(
                consultarPrazos.listarPorVencimento(new PaginaSolicitada(pagina, tamanho)), PrazoResponse::de);
    }
}
