package com.monitordeprazos.prazos.application.port.in;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;

/**
 * Resultado do registro de uma publicação: um prazo novo ou o prazo já registrado com a mesma chave.
 */
public sealed interface ResultadoDoRegistro {

    PrazoRegistrado prazo();

    record Novo(PrazoRegistrado prazo) implements ResultadoDoRegistro {
    }

    record Repetido(PrazoRegistrado prazo) implements ResultadoDoRegistro {
    }
}
