package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.application.port.in.CadastrarSuspensaoCommand;
import com.monitordeprazos.prazos.application.port.in.CadastrarSuspensaoUseCase;
import com.monitordeprazos.prazos.application.port.in.ListarSuspensoesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/suspensoes")
@Tag(name = "Suspensões", description = "Períodos que suspendem a contagem ou alteram o expediente")
class SuspensaoController {

    private final CadastrarSuspensaoUseCase cadastrarSuspensao;
    private final ListarSuspensoesUseCase listarSuspensoes;

    SuspensaoController(CadastrarSuspensaoUseCase cadastrarSuspensao, ListarSuspensoesUseCase listarSuspensoes) {
        this.cadastrarSuspensao = cadastrarSuspensao;
        this.listarSuspensoes = listarSuspensoes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra uma suspensão",
            description = "Vale para os prazos calculados depois do cadastro. Prazos já registrados não são recalculados.")
    SuspensaoResponse cadastrar(@Valid @RequestBody CadastrarSuspensaoRequest corpo) {
        return SuspensaoResponse.de(cadastrarSuspensao.cadastrar(
                new CadastrarSuspensaoCommand(corpo.inicio(), corpo.fim(), corpo.tipo(), corpo.motivo())));
    }

    @GetMapping
    @Operation(summary = "Lista as suspensões em ordem de início")
    List<SuspensaoResponse> listar() {
        return listarSuspensoes.listar().stream().map(SuspensaoResponse::de).toList();
    }
}
