package com.br.backend.viamedia.commons.web;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.LinkUnavailableException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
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
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.StreamSupport;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Converte as exceções da aplicação em respostas RFC 9457 com código estável. Erros inesperados são
 * registados no log com o id do pedido e devolvidos sem detalhes internos. Os erros tratados pelo próprio
 * Spring (JSON inválido, método ou tipo de conteúdo não suportado, endereço inexistente) também recebem
 * código e textos em português, e os campos inválidos vêm em {@code fields}, com a mensagem de cada um (também
 * nas regras de negócio de campos concretos, como um NIF já registado).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

	private static final String CODE_PROPERTY = "code";

	private static final String FIELDS_PROPERTY = "fields";

	private static final String INVALID_VALUE = "Valor inválido.";

	private static final Map<HttpStatus, Supplier<ProblemDetail>> FRAMEWORK_PROBLEMS = Map.of(
			HttpStatus.BAD_REQUEST, () -> Problems.of(HttpStatus.BAD_REQUEST, "invalid_request", "Pedido inválido",
					"O pedido tem um formato ou valores inválidos."),
			HttpStatus.NOT_FOUND, () -> Problems.of(HttpStatus.NOT_FOUND, "not_found", "Recurso não encontrado", "O endereço pedido não existe."),
			HttpStatus.METHOD_NOT_ALLOWED, () -> Problems.of(HttpStatus.METHOD_NOT_ALLOWED, "method_not_allowed", "Operação não permitida",
					"Este endereço não aceita esta operação."),
			HttpStatus.NOT_ACCEPTABLE, () -> Problems.of(HttpStatus.NOT_ACCEPTABLE, "not_acceptable", "Formato de resposta não suportado",
					"A API só responde em JSON."),
			HttpStatus.CONTENT_TOO_LARGE, () -> Problems.of(HttpStatus.CONTENT_TOO_LARGE, "content_too_large", "Pedido demasiado grande",
					"O pedido excede o tamanho máximo permitido."),
			HttpStatus.UNSUPPORTED_MEDIA_TYPE, () -> Problems.of(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupported_media_type",
					"Tipo de conteúdo não suportado", "Envie o pedido em JSON."),
			HttpStatus.SERVICE_UNAVAILABLE, () -> Problems.of(HttpStatus.SERVICE_UNAVAILABLE, "service_unavailable", "Serviço indisponível",
					"O serviço está temporariamente indisponível. Tente de novo dentro de momentos."));

	@ExceptionHandler(DomainRuleViolationException.class)
	ProblemDetail domainRule(DomainRuleViolationException exception) {
		return Problems.of(HttpStatus.UNPROCESSABLE_CONTENT, "domain_rule_violation", "Regra de negócio não cumprida", exception.getMessage());
	}

	@ExceptionHandler(InvalidFieldsException.class)
	ProblemDetail fieldRule(InvalidFieldsException exception) {
		ProblemDetail problem = domainRule(exception);
		problem.setProperty(FIELDS_PROPERTY, exception.getFields());
		return problem;
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	ProblemDetail notFound(ResourceNotFoundException exception) {
		return Problems.of(HttpStatus.NOT_FOUND, "not_found", "Recurso não encontrado", exception.getMessage());
	}

	@ExceptionHandler(LinkUnavailableException.class)
	ProblemDetail linkUnavailable(LinkUnavailableException exception) {
		return Problems.of(HttpStatus.CONFLICT, exception.getCode(), "Link indisponível", exception.getMessage());
	}

	@ExceptionHandler(ResourceConflictException.class)
	ProblemDetail conflict(ResourceConflictException exception) {
		return Problems.of(HttpStatus.CONFLICT, "conflict", "Conflito com o estado atual", exception.getMessage());
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ProblemDetail constraintViolation(ConstraintViolationException exception) {
		Map<String, String> fields = exception.getConstraintViolations().stream()
				.collect(Collectors.toMap(ApiExceptionHandler::lastNode, ConstraintViolation::getMessage, (first, second) -> first));
		return invalidFields(fields);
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
				.collect(Collectors.toMap(error -> error.getField(), error -> message(List.of(error)), (first, second) -> first));
		return ResponseEntity.badRequest().body(invalidFields(fields));
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException exception, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		if (status.is5xxServerError()) {
			return super.handleHandlerMethodValidationException(exception, headers, status, request);
		}
		Map<String, String> fields = exception.getParameterValidationResults().stream()
				.collect(Collectors.toMap(result -> String.valueOf(result.getMethodParameter().getParameterName()),
						result -> message(result.getResolvableErrors()), (first, second) -> first));
		return ResponseEntity.badRequest().body(invalidFields(fields));
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleExceptionInternal(Exception exception, @Nullable Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		Object problem = Optional.ofNullable(body)
				.filter(candidate -> !(candidate instanceof ProblemDetail detail) || hasCode(detail))
				.orElseGet(() -> frameworkProblem(statusCode));
		return super.handleExceptionInternal(exception, problem, headers, statusCode, request);
	}

	private static ProblemDetail invalidFields(Map<String, String> fields) {
		ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "invalid_request", "Pedido inválido", "Há campos com valores inválidos.");
		problem.setProperty(FIELDS_PROPERTY, fields);
		return problem;
	}

	private static String message(List<? extends MessageSourceResolvable> errors) {
		return errors.stream().map(MessageSourceResolvable::getDefaultMessage).filter(Objects::nonNull).findFirst().orElse(INVALID_VALUE);
	}

	private static String lastNode(ConstraintViolation<?> violation) {
		return StreamSupport.stream(violation.getPropertyPath().spliterator(), false)
				.reduce((first, second) -> second)
				.map(Path.Node::getName)
				.orElse(violation.getPropertyPath().toString());
	}

	private static boolean hasCode(ProblemDetail problem) {
		return Optional.ofNullable(problem.getProperties()).map(properties -> properties.containsKey(CODE_PROPERTY)).orElse(false);
	}

	private static ProblemDetail frameworkProblem(HttpStatusCode statusCode) {
		return Optional.ofNullable(HttpStatus.resolve(statusCode.value()))
				.map(FRAMEWORK_PROBLEMS::get)
				.map(Supplier::get)
				.orElseGet(() -> fallbackProblem(statusCode));
	}

	private static ProblemDetail fallbackProblem(HttpStatusCode statusCode) {
		if (statusCode.is5xxServerError()) {
			return Problems.of(statusCode, "internal_error", "Erro interno", "Ocorreu um erro inesperado. Indique o id do pedido ao suporte.");
		}
		return Problems.of(statusCode, "invalid_request", "Pedido inválido", "O pedido não pôde ser tratado.");
	}

}
