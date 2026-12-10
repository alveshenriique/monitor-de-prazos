package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;

/**
 * Domingo de Páscoa no calendário gregoriano, pelo algoritmo de Meeus, Jones e Butcher.
 */
public final class Pascoa {

    private static final int PRIMEIRO_ANO_GREGORIANO = 1583;

    private Pascoa() {
    }

    public static LocalDate domingoDePascoa(int ano) {
        if (ano < PRIMEIRO_ANO_GREGORIANO) {
            throw new IllegalArgumentException(
                    "O cálculo vale a partir de %d, mas o ano foi %d.".formatted(PRIMEIRO_ANO_GREGORIANO, ano));
        }
        int a = ano % 19;
        int b = ano / 100;
        int c = ano % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int mes = (h + l - 7 * m + 114) / 31;
        int dia = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(ano, mes, dia);
    }
}
