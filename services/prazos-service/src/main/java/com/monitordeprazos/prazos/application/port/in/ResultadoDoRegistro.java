package com.monitordeprazos.prazos.application.port.in;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;

/**
 * Resultado do registro de uma publicação.
 *
 * <ul>
 *   <li>{@link Novo}: a chave é nova e o prazo foi calculado e registrado.
 *   <li>{@link Repetido}: a chave já foi usada com o mesmo conteúdo; devolve o prazo registrado.
 *   <li>{@link ChaveReutilizada}: a chave já foi usada com outro conteúdo; nada é gravado.
 * </ul>
 */
public sealed interface ResultadoDoRegistro {

    PrazoRegistrado prazo();

    record Novo(PrazoRegistrado prazo) implements ResultadoDoRegistro {
    }

    record Repetido(PrazoRegistrado prazo) implements ResultadoDoRegistro {
    }

    /**
     * @param prazo o prazo registrado na primeira vez que a chave foi usada
     */
    record ChaveReutilizada(PrazoRegistrado prazo) implements ResultadoDoRegistro {
    }
}
