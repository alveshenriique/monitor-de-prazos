package com.monitordeprazos.notificacao.adapter.in.web;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte erros em respostas Problem Details da RFC 9457.
 *
 * <ul>
 *   <li>400: parâmetro de consulta inválido, como página negativa ou urgência desconhecida.
 * </ul>
 *
 * <p>O campo {@code type} é uma URN {@code urn:monitor-de-prazos:problema:<codigo>}, como no prazos-service.
 */
@RestControllerAdvice
class ProblemasHttp extends ResponseEntityExceptionHandler {

    static final String PREFIXO_TIPO = "urn:monitor-de-prazos:problema:";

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
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe);
        problema.setType(URI.create(PREFIXO_TIPO + "dados-invalidos"));
        problema.setTitle("Dados inválidos");
        return problema;
    }

    private static String mensagem(MessageSourceResolvable erro) {
        return erro.getDefaultMessage() == null ? "valor inválido" : erro.getDefaultMessage();
    }
}
