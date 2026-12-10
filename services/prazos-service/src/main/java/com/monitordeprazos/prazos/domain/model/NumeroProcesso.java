package com.monitordeprazos.prazos.domain.model;

import java.util.regex.Pattern;

/**
 * Número único de processo no padrão da Resolução CNJ 65/2008: NNNNNNN-DD.AAAA.J.TR.OOOO.
 *
 * <p>DD é o dígito verificador, calculado pelo módulo 97 da norma ISO 7064.
 * O número é válido quando NNNNNNN AAAA J TR OOOO DD, lido como um único inteiro, deixa resto 1 na divisão por 97.
 */
public record NumeroProcesso(String valor) {

    private static final Pattern FORMATO_CNJ =
            Pattern.compile("(\\d{7})-(\\d{2})\\.(\\d{4})\\.(\\d)\\.(\\d{2})\\.(\\d{4})");

    public NumeroProcesso {
        if (valor == null) {
            throw new NumeroProcessoInvalidoException("O número do processo é obrigatório.");
        }
        var partes = FORMATO_CNJ.matcher(valor);
        if (!partes.matches()) {
            throw new NumeroProcessoInvalidoException(
                    "O número do processo '%s' não segue o formato NNNNNNN-DD.AAAA.J.TR.OOOO.".formatted(valor));
        }
        String sequencial = partes.group(1);
        String digito = partes.group(2);
        String restante = partes.group(3) + partes.group(4) + partes.group(5) + partes.group(6);
        if (restoModulo97(sequencial + restante + digito) != 1) {
            throw new NumeroProcessoInvalidoException(
                    "O dígito verificador do número do processo '%s' é inválido.".formatted(valor));
        }
    }

    /**
     * Calcula o dígito verificador de um número sem o DD, conforme o anexo da Resolução CNJ 65/2008.
     */
    public static String calcularDigitoVerificador(
            String sequencial, String ano, String segmento, String tribunal, String origem) {
        int resto = restoModulo97(sequencial + ano + segmento + tribunal + origem + "00");
        return "%02d".formatted(98 - resto);
    }

    private static int restoModulo97(String digitos) {
        int resto = 0;
        for (int i = 0; i < digitos.length(); i++) {
            resto = (resto * 10 + Character.digit(digitos.charAt(i), 10)) % 97;
        }
        return resto;
    }

    @Override
    public String toString() {
        return valor;
    }
}
