package com.monitordeprazos.notificacao.adapter.in.web;

import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.in.ConsultarPrazosMonitoradosUseCase;
import com.monitordeprazos.notificacao.application.port.in.FiltroDePrazos;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Optional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prazos-monitorados")
@Tag(name = "Prazos monitorados", description = "Consulta dos prazos acompanhados até o vencimento")
class PrazoMonitoradoController {

    private final ConsultarPrazosMonitoradosUseCase consultarPrazos;

    PrazoMonitoradoController(ConsultarPrazosMonitoradosUseCase consultarPrazos) {
        this.consultarPrazos = consultarPrazos;
    }

    @GetMapping
    @Operation(summary = "Lista os prazos monitorados em ordem de vencimento, com a urgência de hoje",
            description = """
                    A urgência conta dias corridos até o vencimento: VENCIDO, VENCE_HOJE, CRITICO até 2 dias, \
                    ATENCAO até 5 dias e NORMAL. A primeira página é a de número zero. O tamanho vai de 1 a 100.""")
    PaginaResponse<PrazoMonitoradoResponse> listar(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(PaginaSolicitada.TAMANHO_MAXIMO) int tamanho,
            @Parameter(description = "Só os prazos que têm esta urgência hoje")
            @RequestParam Optional<Urgencia> urgencia,
            @Parameter(description = "Trecho do número do processo, com ou sem pontos e traços")
            @RequestParam Optional<@Size(max = 25) @Pattern(regexp = "[0-9.\\-]*",
                    message = "deve ter só dígitos, pontos e traços") String> processo) {
        return PaginaResponse.de(
                consultarPrazos.listar(new FiltroDePrazos(urgencia, processo), new PaginaSolicitada(pagina, tamanho)),
                PrazoMonitoradoResponse::de);
    }
}
