package com.monitordeprazos.notificacao.adapter.out.persistence;

import com.monitordeprazos.notificacao.domain.model.DiaDesconsiderado;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converte entre {@link PrazoMonitorado} e {@link PrazoMonitoradoEntity}. Os dias desconsiderados viram um
 * array JSON com formato próprio da tabela, independente dos tipos do domínio.
 */
@Component
class PrazoMonitoradoMapper {

    record DiaDesconsideradoJson(LocalDate data, String motivo, String descricao) {
    }

    private static final TypeReference<List<DiaDesconsideradoJson>> LISTA_DE_DIAS = new TypeReference<>() {
    };

    private final JsonMapper jsonMapper;

    PrazoMonitoradoMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    PrazoMonitoradoEntity paraEntidade(PrazoMonitorado prazo, UUID eventId, Instant recebidoEm) {
        List<DiaDesconsideradoJson> dias = prazo.diasDesconsiderados().stream()
                .map(dia -> new DiaDesconsideradoJson(dia.data(), dia.motivo(), dia.descricao()))
                .toList();
        return new PrazoMonitoradoEntity(
                prazo.prazoId(),
                prazo.numeroProcesso(),
                prazo.dataPublicacao(),
                prazo.inicioContagem(),
                prazo.vencimento(),
                prazo.diasUteis(),
                jsonMapper.writeValueAsString(dias),
                eventId,
                recebidoEm);
    }

    PrazoMonitorado paraDominio(PrazoMonitoradoEntity entidade) {
        List<DiaDesconsiderado> dias = jsonMapper.readValue(entidade.getDiasDesconsiderados(), LISTA_DE_DIAS).stream()
                .map(dia -> new DiaDesconsiderado(dia.data(), dia.motivo(), dia.descricao()))
                .toList();
        return new PrazoMonitorado(
                entidade.getId(),
                entidade.getNumeroProcesso(),
                entidade.getDataPublicacao(),
                entidade.getInicioContagem(),
                entidade.getVencimento(),
                entidade.getDiasUteis(),
                dias);
    }
}
