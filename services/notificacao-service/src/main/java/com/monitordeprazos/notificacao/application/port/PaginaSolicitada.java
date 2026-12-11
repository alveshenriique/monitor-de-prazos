package com.monitordeprazos.notificacao.application.port;

/**
 * Página pedida numa listagem. A primeira página é a de número zero.
 */
public record PaginaSolicitada(int numero, int tamanho) {

    public static final int TAMANHO_MAXIMO = 100;

    public PaginaSolicitada {
        if (numero < 0) {
            throw new IllegalArgumentException("O número da página não pode ser negativo: " + numero);
        }
        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "O tamanho da página deve estar entre 1 e %d: %d".formatted(TAMANHO_MAXIMO, tamanho));
        }
    }

    public long deslocamento() {
        return (long) numero * tamanho;
    }
}
