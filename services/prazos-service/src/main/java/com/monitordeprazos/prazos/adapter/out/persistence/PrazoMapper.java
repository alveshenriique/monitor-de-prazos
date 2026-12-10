package com.monitordeprazos.prazos.adapter.out.persistence;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.domain.model.DiaDesconsiderado;
import com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.Prazo;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converte entre {@link PrazoRegistrado} e {@link PrazoEntity}. Os dias desconsiderados viram um array JSON
 * com formato próprio da tabela, independente dos tipos do domínio.
 */
@Component
class PrazoMapper {

    record DiaDesconsideradoJson(LocalDate data, String motivo, String descricao) {
    }

    private static final TypeReference<List<DiaDesconsideradoJson>> LISTA_DE_DIAS = new TypeReference<>() {
    };

    private final JsonMapper jsonMapper;

    PrazoMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    PrazoEntity paraEntidade(PrazoRegistrado registrado) {
        Prazo prazo = registrado.prazo();
        List<DiaDesconsideradoJson> dias = prazo.diasDesconsiderados().stream()
                .map(dia -> new DiaDesconsideradoJson(dia.data(), dia.motivo().name(), dia.descricao()))
                .toList();
        return new PrazoEntity(
                registrado.id(),
                prazo.numeroProcesso().valor(),
                prazo.dataDisponibilizacao(),
                prazo.dataPublicacao(),
                prazo.inicioContagem(),
                prazo.vencimento(),
                prazo.diasUteis(),
                jsonMapper.writeValueAsString(dias),
                registrado.registradoEm());
    }

    PrazoRegistrado paraDominio(PrazoEntity entidade) {
        List<DiaDesconsiderado> dias = jsonMapper.readValue(entidade.getDiasDesconsiderados(), LISTA_DE_DIAS).stream()
                .map(dia -> new DiaDesconsiderado(
                        dia.data(), MotivoDesconsideracao.valueOf(dia.motivo()), dia.descricao()))
                .toList();
        var prazo = new Prazo(
                new NumeroProcesso(entidade.getNumeroProcesso()),
                entidade.getDataDisponibilizacao(),
                entidade.getDataPublicacao(),
                entidade.getInicioContagem(),
                entidade.getVencimento(),
                entidade.getDiasUteis(),
                dias);
        return new PrazoRegistrado(entidade.getId(), entidade.getRegistradoEm(), prazo);
    }
}
