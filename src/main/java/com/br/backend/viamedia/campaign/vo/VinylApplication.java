package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.organization.enums.DamagePolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.Objects;

/**
 * Regras de aplicação do vinil numa campanha: tamanho, peças de interior, quilometragem diária mínima,
 * regras de instalação e a política de danos acordada com o instalador.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record VinylApplication(
		@Enumerated(EnumType.STRING) @Column(name = "vinyl_size", length = 6) VinylSize size,
		@JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "interior_items", columnDefinition = "text[]") String[] interiorItems,
		@Column(name = "min_daily_km") Integer minDailyKm,
		@JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "install_rules", columnDefinition = "text[]") String[] installRules,
		@Enumerated(EnumType.STRING) @Column(name = "damage_policy", length = 20) DamagePolicy damagePolicy) {

	private static final String[] NONE = new String[0];

	public VinylApplication {
		DomainGuard.notNull(size, "O tamanho do vinil");
		DomainGuard.notNull(damagePolicy, "A política de danos");
		DomainGuard.require(minDailyKm == null || minDailyKm >= 0, "A quilometragem mínima não pode ser negativa.");
		interiorItems = Objects.requireNonNullElse(interiorItems, NONE).clone();
		installRules = Objects.requireNonNullElse(installRules, NONE).clone();
	}

	public List<String> interiorItemList() {
		return List.of(interiorItems);
	}

	public List<String> installRuleList() {
		return List.of(installRules);
	}

}
