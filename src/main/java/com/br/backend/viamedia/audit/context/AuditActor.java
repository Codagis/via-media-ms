package com.br.backend.viamedia.audit.context;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Quem está a executar a operação, lido do contexto de segurança: o id da pessoa (quando o principal é
 * um UUID) e o nome com que se autenticou. Sem autenticação, a operação fica atribuída ao sistema.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record AuditActor(UUID id, String name) {

	public static final AuditActor SYSTEM = new AuditActor(null, null);

	private static final Pattern UUID_FORMAT = Pattern.compile("^[0-9a-fA-F]{8}-([0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}$");

	public static AuditActor current() {
		return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
				.filter(Authentication::isAuthenticated)
				.filter(authentication -> !(authentication instanceof AnonymousAuthenticationToken))
				.map(Authentication::getName)
				.map(AuditActor::named)
				.orElse(SYSTEM);
	}

	private static AuditActor named(String name) {
		UUID id = Optional.of(name).filter(UUID_FORMAT.asMatchPredicate()).map(UUID::fromString).orElse(null);
		return new AuditActor(id, name);
	}

	public String idText() {
		return Objects.toString(id, "");
	}

	public String nameText() {
		return Objects.requireNonNullElse(name, "");
	}

}
