package com.monitordeprazos.prazos.application.port.in;

import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import java.time.LocalDate;

/**
 * Pedido de cadastro de uma suspensão. O domínio valida o período, o tipo e o motivo.
 */
public record CadastrarSuspensaoCommand(LocalDate inicio, LocalDate fim, TipoSuspensao tipo, String motivo) {
}
