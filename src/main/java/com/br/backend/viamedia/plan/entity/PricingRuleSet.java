package com.br.backend.viamedia.plan.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Versão das regras de preço das campanhas (preço base por categoria, fatores de cidade, de aplicação e
 * de tamanho, descontos por duração e taxa da plataforma), guardada em JSON. Só uma versão está ativa;
 * as anteriores explicam os orçamentos já emitidos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "pricing_rule_set", indexes = @Index(name = "ux_pricing_rule_set_active", columnList = "active", unique = true))
public class PricingRuleSet extends AuditableEntity {

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "rules", nullable = false, columnDefinition = "jsonb")
	private String rules;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Column(name = "created_by")
	private UUID createdBy;

	public PricingRuleSet(String rules, UUID createdBy) {
		this.rules = DomainGuard.notBlank(rules, "As regras de preço");
		this.createdBy = createdBy;
	}

	public void activate() {
		this.active = true;
	}

	public void deactivate() {
		this.active = false;
	}

}
