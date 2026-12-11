package com.monitordeprazos.notificacao.application.port.in;

import com.monitordeprazos.notificacao.domain.model.Urgencia;
import java.util.Objects;
import java.util.Optional;

/**
 * Filtros da listagem de prazos monitorados.
 *
 * @param urgencia só os prazos que têm esta urgência hoje
 * @param digitosDoProcesso só os prazos cujo número do processo, sem pontos e traços, contém estes dígitos
 */
public record FiltroDePrazos(Optional<Urgencia> urgencia, Optional<String> digitosDoProcesso) {

    public FiltroDePrazos {
        Objects.requireNonNull(urgencia, "urgencia");
        digitosDoProcesso = digitosDoProcesso.map(trecho -> trecho.replaceAll("[.\\-\\s]", ""))
                .filter(digitos -> !digitos.isEmpty());
        digitosDoProcesso.ifPresent(digitos -> {
            if (!digitos.chars().allMatch(Character::isDigit)) {
                throw new IllegalArgumentException("O trecho do número do processo só pode ter dígitos: " + digitos);
            }
        });
    }

    public static FiltroDePrazos nenhum() {
        return new FiltroDePrazos(Optional.empty(), Optional.empty());
    }

    public static FiltroDePrazos porUrgencia(Urgencia urgencia) {
        return new FiltroDePrazos(Optional.of(urgencia), Optional.empty());
    }
}
