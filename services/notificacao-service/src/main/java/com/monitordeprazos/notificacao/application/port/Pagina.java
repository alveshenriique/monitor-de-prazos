package com.monitordeprazos.notificacao.application.port;

import java.util.List;
import java.util.function.Function;

/**
 * Uma página de resultados de uma listagem.
 */
public record Pagina<T>(List<T> itens, int numero, int tamanho, long totalItens) {

    public Pagina {
        itens = List.copyOf(itens);
    }

    public int totalPaginas() {
        return (int) ((totalItens + tamanho - 1) / tamanho);
    }

    public <R> Pagina<R> map(Function<T, R> conversao) {
        return new Pagina<>(itens.stream().map(conversao).toList(), numero, tamanho, totalItens);
    }
}
