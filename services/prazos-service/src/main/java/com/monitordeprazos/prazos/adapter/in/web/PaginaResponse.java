package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.application.port.Pagina;
import java.util.List;
import java.util.function.Function;

record PaginaResponse<T>(List<T> itens, int pagina, int tamanho, long totalItens, int totalPaginas) {

    static <D, T> PaginaResponse<T> de(Pagina<D> pagina, Function<D, T> conversao) {
        Pagina<T> convertida = pagina.map(conversao);
        return new PaginaResponse<>(convertida.itens(), convertida.numero(), convertida.tamanho(),
                convertida.totalItens(), convertida.totalPaginas());
    }
}
