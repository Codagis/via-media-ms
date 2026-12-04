package com.br.backend.viamedia.security.web;

import com.br.backend.viamedia.commons.web.Problems;
import com.br.backend.viamedia.security.authentication.StepUpRequiredException;
import com.br.backend.viamedia.security.config.SecurityProperties;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Erros de segurança lançados dentro dos controladores e serviços: step-up em falta (RFC 9470), acesso
 * recusado pela segurança de métodos e falhas do Keycloak. Tem precedência sobre o tratador genérico.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class SecurityExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(SecurityExceptionHandler.class);

	private final SecurityProperties properties;

	@ExceptionHandler(StepUpRequiredException.class)
	ResponseEntity<ProblemDetail> stepUpRequired(StepUpRequiredException exception) {
		String challenge = "Bearer error=\"insufficient_user_authentication\", error_description=\"Confirme novamente a identidade com o segundo fator\", "
				+ "max_age=" + properties.stepUpMaxAge().toSeconds();
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.WWW_AUTHENTICATE, challenge)
				.body(Problems.of(HttpStatus.UNAUTHORIZED, "step_up_required", "Confirmação de identidade necessária", exception.getMessage()));
	}

	@ExceptionHandler(AccessDeniedException.class)
	ProblemDetail accessDenied(AccessDeniedException exception) {
		return ProblemAccessDeniedHandler.restrictionOf(exception)
				.map(restriction -> Problems.of(HttpStatus.FORBIDDEN, restriction.getCode(), "Acesso recusado", restriction.getDetail()))
				.orElseGet(() -> Problems.of(HttpStatus.FORBIDDEN, "forbidden", "Acesso recusado", "Não tem permissão para esta operação."));
	}

	@ExceptionHandler(KeycloakIntegrationException.class)
	ProblemDetail identityProviderUnavailable(KeycloakIntegrationException exception) {
		LOGGER.error("Falha na integração com o Keycloak", exception);
		return Problems.of(HttpStatus.BAD_GATEWAY, "identity_provider_unavailable", "Fornecedor de identidade indisponível",
				"Não foi possível concluir a operação no serviço de autenticação. Tente novamente dentro de momentos.");
	}

}
