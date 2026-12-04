package com.br.backend.viamedia.commons.web;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converte as exceções da aplicação em respostas RFC 9457 com código estável. Erros inesperados são
 * registados no log com o id do pedido e devolvidos sem detalhes internos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(DomainRuleViolationException.class)
	ProblemDetail domainRule(DomainRuleViolationException exception) {
		return Problems.of(HttpStatus.UNPROCESSABLE_CONTENT, "domain_rule_violation", "Regra de negócio não cumprida", exception.getMessage());
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	ProblemDetail notFound(ResourceNotFoundException exception) {
		return Problems.of(HttpStatus.NOT_FOUND, "not_found", "Recurso não encontrado", exception.getMessage());
	}

	@ExceptionHandler(ResourceConflictException.class)
	ProblemDetail conflict(ResourceConflictException exception) {
		return Problems.of(HttpStatus.CONFLICT, "conflict", "Conflito com o estado atual", exception.getMessage());
	}

	@ExceptionHandler(Exception.class)
	ProblemDetail unexpected(Exception exception) {
		LOGGER.error("Erro inesperado ao tratar o pedido", exception);
		return Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Erro interno", "Ocorreu um erro inesperado. Indique o id do pedido ao suporte.");
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		Map<String, String> fields = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(error -> error.getField(), error -> String.valueOf(error.getDefaultMessage()), (first, second) -> first));
		ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "invalid_request", "Pedido inválido", "Há campos com valores inválidos.");
		problem.setProperty("fields", fields);
		return ResponseEntity.badRequest().body(problem);
	}

}
