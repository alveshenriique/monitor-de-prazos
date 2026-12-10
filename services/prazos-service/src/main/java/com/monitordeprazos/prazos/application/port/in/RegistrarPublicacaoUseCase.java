package com.monitordeprazos.prazos.application.port.in;

/**
 * Registra uma publicação e calcula o seu prazo, de forma idempotente pela chave do comando.
 */
public interface RegistrarPublicacaoUseCase {

    ResultadoDoRegistro registrar(RegistrarPublicacaoCommand comando);
}
