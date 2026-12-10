package com.monitordeprazos.prazos.application.service;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoUseCase;
import com.monitordeprazos.prazos.application.port.in.ResultadoDoRegistro;
import com.monitordeprazos.prazos.application.port.out.PrazoCalculado;
import com.monitordeprazos.prazos.application.port.out.PrazoRepository;
import com.monitordeprazos.prazos.application.port.out.RegistroDeChaves;
import com.monitordeprazos.prazos.application.port.out.RegistroDeEventos;
import com.monitordeprazos.prazos.application.port.out.SuspensaoRepository;
import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import com.monitordeprazos.prazos.domain.service.CalculadoraDePrazo;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra uma publicação e calcula o seu prazo de forma idempotente.
 *
 * <p>Tudo acontece numa transação: o prazo, a chave de idempotência e o evento {@link PrazoCalculado}
 * são gravados juntos ou nenhum é gravado. A chave tem restrição de unicidade no banco; quando duas
 * requisições com a mesma chave chegam juntas, a que perde a reserva devolve o prazo da vencedora.
 */
public class RegistrarPublicacaoService implements RegistrarPublicacaoUseCase {

    /**
     * Folga, em dias corridos, somada ao fim da janela de busca de suspensões.
     * Cobre o recesso de 32 dias com sobra.
     */
    static final int FOLGA_DA_JANELA_EM_DIAS = 45;

    private final CalculadoraDePrazo calculadora;
    private final PrazoRepository prazoRepository;
    private final SuspensaoRepository suspensaoRepository;
    private final RegistroDeChaves registroDeChaves;
    private final RegistroDeEventos registroDeEventos;
    private final Clock clock;

    public RegistrarPublicacaoService(
            CalculadoraDePrazo calculadora,
            PrazoRepository prazoRepository,
            SuspensaoRepository suspensaoRepository,
            RegistroDeChaves registroDeChaves,
            RegistroDeEventos registroDeEventos,
            Clock clock) {
        this.calculadora = Objects.requireNonNull(calculadora, "calculadora");
        this.prazoRepository = Objects.requireNonNull(prazoRepository, "prazoRepository");
        this.suspensaoRepository = Objects.requireNonNull(suspensaoRepository, "suspensaoRepository");
        this.registroDeChaves = Objects.requireNonNull(registroDeChaves, "registroDeChaves");
        this.registroDeEventos = Objects.requireNonNull(registroDeEventos, "registroDeEventos");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    @Transactional
    public ResultadoDoRegistro registrar(RegistrarPublicacaoCommand comando) {
        String chave = comando.chaveIdempotencia();
        Optional<PrazoRegistrado> existente = prazoDaChave(chave);
        if (existente.isPresent()) {
            return new ResultadoDoRegistro.Repetido(existente.get());
        }

        var publicacao = new Publicacao(
                new NumeroProcesso(comando.numeroProcesso()), comando.dataDisponibilizacao(), comando.prazoEmDias());
        Prazo prazo = calcular(publicacao);
        Instant agora = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
        var registrado = new PrazoRegistrado(UUID.randomUUID(), agora, prazo);

        if (!registroDeChaves.reservar(chave, registrado.id())) {
            return new ResultadoDoRegistro.Repetido(prazoDaChave(chave).orElseThrow(() -> new IllegalStateException(
                    "A chave %s foi reservada por outra requisição, mas o prazo não foi encontrado.".formatted(chave))));
        }
        prazoRepository.salvar(registrado);
        registroDeEventos.registrar(PrazoCalculado.de(registrado, UUID.randomUUID(), agora));
        return new ResultadoDoRegistro.Novo(registrado);
    }

    private Optional<PrazoRegistrado> prazoDaChave(String chave) {
        return registroDeChaves.prazoDaChave(chave).flatMap(prazoRepository::buscarPorId);
    }

    /**
     * Calcula o prazo com as suspensões de uma janela que começa na disponibilização. Se o vencimento
     * passar do fim da janela, alguma suspensão posterior pode ter ficado de fora: a janela cresce
     * e o cálculo se repete até o vencimento caber nela.
     */
    private Prazo calcular(Publicacao publicacao) {
        LocalDate inicio = publicacao.dataDisponibilizacao();
        LocalDate fim = inicio.plusDays(publicacao.prazoEmDias() * 2L + FOLGA_DA_JANELA_EM_DIAS);
        while (true) {
            var calendario = new CalendarioForense(suspensaoRepository.buscarQueAfetam(inicio, fim));
            Prazo prazo = calculadora.calcular(publicacao, calendario);
            if (!prazo.vencimento().isAfter(fim)) {
                return prazo;
            }
            fim = prazo.vencimento().plusDays(FOLGA_DA_JANELA_EM_DIAS);
        }
    }
}
