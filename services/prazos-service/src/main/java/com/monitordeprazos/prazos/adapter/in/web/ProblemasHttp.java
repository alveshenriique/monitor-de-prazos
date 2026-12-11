package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.domain.model.DominioException;
import com.monitordeprazos.prazos.domain.model.NumeroProcessoInvalidoException;
import com.monitordeprazos.prazos.domain.model.PublicacaoInvalidaException;
import com.monitordeprazos.prazos.domain.model.SuspensaoInvalidaException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte erros em respostas Problem Details da RFC 9457.
 *
 * <ul>
 *   <li>400: corpo ilegível, campo obrigatório ausente, parâmetro inválido ou Idempotency-Key ausente.
 *   <li>404: prazo inexistente.
 *   <li>422: violação de regra de negócio, vinda das exceções do domínio, ou Idempotency-Key já usada
 *       com outro conteúdo.
 * </ul>
 *
 * <p>O campo {@code type} é uma URN {@code urn:monitor-de-prazos:problema:<codigo>}.
 */
@RestControllerAdvice
class ProblemasHttp extends ResponseEntityExceptionHandler {

    static final String PREFIXO_TIPO = "urn:monitor-de-prazos:problema:";

    @ExceptionHandler(DominioException.class)
    ProblemDetail regraDeNegocio(DominioException excecao, HttpServletRequest request) {
        String codigo = switch (excecao) {
            case NumeroProcessoInvalidoException e -> "numero-processo-invalido";
            case PublicacaoInvalidaException e -> "publicacao-invalida";
            case SuspensaoInvalidaException e -> "suspensao-invalida";
        };
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, codigo, "Regra de negócio violada", excecao.getMessage(),
                request);
    }

    @ExceptionHandler(ChaveDeIdempotenciaInvalidaException.class)
    ProblemDetail chaveDeIdempotenciaInvalida(ChaveDeIdempotenciaInvalidaException excecao, HttpServletRequest request) {
        return problema(HttpStatus.BAD_REQUEST, "chave-de-idempotencia-invalida", "Chave de idempotência inválida",
                excecao.getMessage(), request);
    }

    @ExceptionHandler(ChaveDeIdempotenciaReutilizadaException.class)
    ProblemDetail chaveDeIdempotenciaReutilizada(
            ChaveDeIdempotenciaReutilizadaException excecao, HttpServletRequest request) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "chave-de-idempotencia-reutilizada",
                "Chave de idempotência reutilizada", excecao.getMessage(), request);
    }

    @ExceptionHandler(PrazoNaoEncontradoException.class)
    ProblemDetail prazoNaoEncontrado(PrazoNaoEncontradoException excecao, HttpServletRequest request) {
        return problema(HttpStatus.NOT_FOUND, "prazo-nao-encontrado", "Prazo não encontrado", excecao.getMessage(),
                request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail corpo = problema(HttpStatus.BAD_REQUEST, "requisicao-malformada", "Requisição malformada",
                "O corpo da requisição não é um JSON válido ou tem um valor em formato inesperado.", null);
        return handleExceptionInternal(ex, corpo, headers, HttpStatus.BAD_REQUEST, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> erros = ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparing(FieldError::getField))
                .map(erro -> Map.of("campo", erro.getField(), "mensagem", mensagem(erro)))
                .toList();
        ProblemDetail corpo = dadosInvalidos("Um ou mais campos do corpo são inválidos.");
        corpo.setProperty("erros", erros);
        return handleExceptionInternal(ex, corpo, headers, HttpStatus.BAD_REQUEST, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> erros = ex.getParameterValidationResults().stream()
                .flatMap(resultado -> resultado.getResolvableErrors().stream().map(erro -> Map.of(
                        "campo", String.valueOf(resultado.getMethodParameter().getParameterName()),
                        "mensagem", mensagem(erro))))
                .toList();
        ProblemDetail corpo = dadosInvalidos("Um ou mais parâmetros da requisição são inválidos.");
        corpo.setProperty("erros", erros);
        return handleExceptionInternal(ex, corpo, headers, HttpStatus.BAD_REQUEST, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail corpo = dadosInvalidos(
                "O valor '%s' não é válido para %s.".formatted(ex.getValue(), ex.getPropertyName()));
        return handleExceptionInternal(ex, corpo, headers, HttpStatus.BAD_REQUEST, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problema && problema.getInstance() == null
                && request instanceof ServletWebRequest servlet) {
            problema.setInstance(URI.create(servlet.getRequest().getRequestURI()));
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    private static ProblemDetail dadosInvalidos(String detalhe) {
        return problema(HttpStatus.BAD_REQUEST, "dados-invalidos", "Dados inválidos", detalhe, null);
    }

    private static ProblemDetail problema(
            HttpStatus status, String codigo, String titulo, String detalhe, HttpServletRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setType(URI.create(PREFIXO_TIPO + codigo));
        problema.setTitle(titulo);
        if (request != null) {
            problema.setInstance(URI.create(request.getRequestURI()));
        }
        return problema;
    }

    private static String mensagem(MessageSourceResolvable erro) {
        return erro.getDefaultMessage() == null ? "valor inválido" : erro.getDefaultMessage();
    }
}
