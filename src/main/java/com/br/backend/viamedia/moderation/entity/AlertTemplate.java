package com.br.backend.viamedia.moderation.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.moderation.enums.AccountAlertKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Modelo de mensagem dos alertas (suspensão e bloqueio), com as variáveis {nome}, {conta}, {motivo}
 * e {prazo} preenchidas no momento do envio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "alert_template")
public class AlertTemplate extends AuditableEntity {

	private static final Pattern VARIABLE = Pattern.compile("\\{(nome|conta|motivo|prazo)}");

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, unique = true, updatable = false, length = 10)
	private AccountAlertKind kind;

	@Column(name = "body", nullable = false, columnDefinition = "text")
	private String body;

	public AlertTemplate(AccountAlertKind kind, String body) {
		this.kind = DomainGuard.notNull(kind, "O tipo de alerta");
		rewrite(body);
	}

	public void rewrite(String body) {
		this.body = DomainGuard.notBlank(body, "O texto do modelo");
	}

	public String render(Map<String, String> values) {
		Matcher matcher = VARIABLE.matcher(body);
		return matcher.replaceAll(match -> Matcher.quoteReplacement(values.getOrDefault(match.group(1), match.group())));
	}

}
